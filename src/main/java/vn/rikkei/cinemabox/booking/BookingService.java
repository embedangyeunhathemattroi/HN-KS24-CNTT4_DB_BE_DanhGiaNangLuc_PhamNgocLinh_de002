package vn.rikkei.cinemabox.booking;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import vn.rikkei.cinemabox.common.*;
import vn.rikkei.cinemabox.customer.*;
import vn.rikkei.cinemabox.showtime.*;
import vn.rikkei.cinemabox.payment.PaymentGateway;

@Service
public class BookingService {
    private final CustomerRepository customers;
    private final ShowtimeRepository showtimes;
    private final BookingRepository bookings;
    private final PaymentGateway payment;

    public BookingService(CustomerRepository customers, ShowtimeRepository showtimes,
                          BookingRepository bookings, PaymentGateway payment) {
        this.customers = customers;
        this.showtimes = showtimes;
        this.bookings = bookings;
        this.payment = payment;
    }

    @Transactional
    public BookingDetailResponse create(CreateBookingRequest req) {
        Customer c = customers.findById(req.customerId())
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy khách " + req.customerId()));
        Showtime s = showtimes.findByIdForUpdate(req.showtimeId())
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy suất chiếu " + req.showtimeId()));
        int qty = req.quantity();
        if (s.getAvailableSeats() < qty)
            throw new BusinessException(HttpStatus.CONFLICT,
                    "NOT_ENOUGH_SEATS", "Không đủ ghế");
        long amount = s.getPrice() * qty;
        if ("GOLD".equals(c.getMemberLevel()))
            amount = amount * 9 / 10;
        s.setAvailableSeats(s.getAvailableSeats() - qty);
        String ref = payment.charge(c.getId(), amount);
        Booking b = new Booking();
        b.setCustomer(c);
        b.setShowtime(s);
        b.setQuantity(qty);
        b.setTotalAmount(amount);
        b.setStatus("CONFIRMED");
        b.setPaymentRef(ref);
        return BookingDetailResponse.from(bookings.save(b));
    }
}
