package vn.rikkei.cinemabox.booking;

public class CreateBookingRequest {
    private Long customerId;
    private Long showtimeId;
    private int numberOfTickets;

    public CreateBookingRequest() {
    }

    public CreateBookingRequest(Long customerId, Long showtimeId, int numberOfTickets) {
        this.customerId = customerId;
        this.showtimeId = showtimeId;
        this.numberOfTickets = numberOfTickets;
    }

    public Long getCustomerId() {
        return customerId;
    }

    public void setCustomerId(Long customerId) {
        this.customerId = customerId;
    }

    public Long getShowtimeId() {
        return showtimeId;
    }

    public void setShowtimeId(Long showtimeId) {
        this.showtimeId = showtimeId;
    }

    public int getNumberOfTickets() {
        return numberOfTickets;
    }

    public void setNumberOfTickets(int numberOfTickets) {
        this.numberOfTickets = numberOfTickets;
    }
}