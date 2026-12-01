package vn.rikkei.cinemabox.booking;

import org.springframework.data.jpa.repository.JpaRepository;
public class BookingService {
    private final BookingRepository repository;

    public BookingService(BookingRepository repository) {
        this.repository = repository;
    }

    public BookingResponse create(CreateBookingRequest req) {
        Booking booking = new Booking();
        booking.setMovieTitle(req.getMovieTitle());
        booking.setShowTime(req.getShowTime());
        booking.setSeats(req.getSeats());
        booking.setCustomerName(req.getCustomerName());
        booking.setCustomerEmail(req.getCustomerEmail());

        Booking savedBooking = repository.save(booking);
        return new BookingResponse(savedBooking);
    }
}