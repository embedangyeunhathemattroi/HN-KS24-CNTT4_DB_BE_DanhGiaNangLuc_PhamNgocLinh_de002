package vn.rikkei.cinemabox;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.util.ArrayList;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:bookingtests;MODE=MySQL;DB_CLOSE_DELAY=-1;LOCK_TIMEOUT=10000")
@AutoConfigureMockMvc
class BookingIntegrationTest {
    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    private long standard;
    private long gold;
    private long showtime;

    @BeforeEach
    void prepareShowtime() {
        standard = jdbc.queryForObject("SELECT MIN(id) FROM customers WHERE member_level='STANDARD'", Long.class);
        gold = jdbc.queryForObject("SELECT MIN(id) FROM customers WHERE member_level='GOLD'", Long.class);
        jdbc.update("""
                INSERT INTO showtimes(movie_id, room_id, start_time, price, available_seats)
                VALUES ((SELECT MIN(id) FROM movies), (SELECT MIN(id) FROM rooms), CURRENT_TIMESTAMP, 125001, 12)
                """);
        showtime = jdbc.queryForObject("SELECT MAX(id) FROM showtimes", Long.class);
    }

    @Test
    void paymentFailureRollsBackSeatsAndBooking() throws Exception {
        book(standard, 8).andExpect(status().isPaymentRequired())
                .andExpect(jsonPath("$.error").value("PAYMENT_FAILED"));
        assertState(12, 0, 0);
    }

    @Test
    void concurrentBookingsSellExactlyAvailableSeats() throws Exception {
        jdbc.update("UPDATE showtimes SET available_seats=5 WHERE id=?", showtime);
        var requests = new ArrayList<MockHttpServletRequestBuilder>();
        for (int i = 0; i < 12; i++) {
            requests.add(bookingRequest(standard, 1));
        }
        var responses = concurrentResponses(requests);
        var statuses = responses.stream().map(MockHttpServletResponse::getStatus).toList();
        assertEquals(5, statuses.stream().filter(code -> code == 201).count());
        assertEquals(7, statuses.stream().filter(code -> code == 409).count());
        assertTrue(responses.stream().filter(r -> r.getStatus() == 409)
                .allMatch(r -> new String(r.getContentAsByteArray(), StandardCharsets.UTF_8)
                        .contains("\"error\":\"NOT_ENOUGH_SEATS\"")));
        assertState(0, 5, 5);
    }

    @Test
    void concurrentPaymentRejectionsLeaveSeatsForSuccessfulRequests() throws Exception {
        var requests = new ArrayList<MockHttpServletRequestBuilder>();
        for (int i = 0; i < 4; i++) {
            requests.add(bookingRequest(standard, 8));
            requests.add(bookingRequest(standard, 1));
        }
        var responses = concurrentResponses(requests);
        var statuses = responses.stream().map(MockHttpServletResponse::getStatus).toList();
        assertEquals(4, statuses.stream().filter(code -> code == 201).count());
        assertEquals(4, statuses.stream().filter(code -> code == 402).count());
        assertTrue(responses.stream().filter(r -> r.getStatus() == 402)
                .allMatch(r -> new String(r.getContentAsByteArray(), StandardCharsets.UTF_8)
                        .contains("\"error\":\"PAYMENT_FAILED\"")));
        assertState(8, 4, 4);
    }

    @Test
    void concurrentBookingsOnTwoShowtimesPreserveBothInvariants() throws Exception {
        jdbc.update("UPDATE showtimes SET available_seats=3 WHERE id=?", showtime);
        jdbc.update("""
                INSERT INTO showtimes(movie_id, room_id, start_time, price, available_seats)
                VALUES ((SELECT MIN(id) FROM movies), (SELECT MIN(id) FROM rooms), CURRENT_TIMESTAMP, 125001, 3)
                """);
        long second = jdbc.queryForObject("SELECT MAX(id) FROM showtimes", Long.class);
        var requests = new ArrayList<MockHttpServletRequestBuilder>();
        for (int i = 0; i < 6; i++) {
            requests.add(bookingRequest(standard, showtime, 1));
            requests.add(bookingRequest(standard, second, 1));
        }
        var responses = concurrentResponses(requests);
        for (int i = 0; i < responses.size(); i++) {
            int expected = i % 2 == 0 ? (int) showtime : (int) second;
            var response = responses.get(i);
            assertTrue(response.getStatus() == 201 || response.getStatus() == 409);
            if (response.getStatus() == 201) {
                assertTrue(response.getContentAsString().contains("\"showtimeId\":" + expected));
            } else {
                assertTrue(response.getContentAsString().contains("\"error\":\"NOT_ENOUGH_SEATS\""));
            }
        }
        assertState(0, 3, 3);
        assertEquals(0, jdbc.queryForObject("SELECT available_seats FROM showtimes WHERE id=?", Integer.class, second));
        assertEquals(3, jdbc.queryForObject("SELECT COUNT(*) FROM bookings WHERE showtime_id=? AND status='CONFIRMED'", Integer.class, second));
        assertEquals(0, jdbc.queryForObject("""
                SELECT COUNT(*) FROM bookings WHERE showtime_id=? AND status='CONFIRMED'
                AND (payment_ref IS NULL OR TRIM(payment_ref)='')
                """, Integer.class, second));
    }

    @Test
    void goldDiscountRoundsDownAndConcurrentCancellationRestoresSeatsOnce() throws Exception {
        book(gold, 3).andExpect(status().isCreated())
                .andExpect(jsonPath("$.totalAmount").value(337502))
                .andExpect(jsonPath("$.status").value("CONFIRMED"))
                .andExpect(jsonPath("$.paymentRef").isNotEmpty());
        assertState(9, 1, 3);
        long id = jdbc.queryForObject("SELECT id FROM bookings WHERE showtime_id=?", Long.class, showtime);
        String path = "/api/bookings/{id}/cancel";
        assertEquals(List.of(200, 409),
                concurrentStatuses(List.of(post(path, id), post(path, id))).stream().sorted().toList());
        assertEquals("CANCELLED", jdbc.queryForObject("SELECT status FROM bookings WHERE id=?", String.class, id));
        mvc.perform(post(path, id)).andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("INVALID_STATE"));
        assertState(12, 1, 0);
    }

    @Test
    void databaseRejectsNegativeSeats() {
        assertThrows(DataIntegrityViolationException.class,
                () -> jdbc.update("UPDATE showtimes SET available_seats=-1 WHERE id=?", showtime));
        assertState(12, 0, 0);
    }

    private ResultActions book(long customer, int quantity) throws Exception {
        return mvc.perform(bookingRequest(customer, quantity));
    }

    private MockHttpServletRequestBuilder bookingRequest(long customer, int quantity) {
        return bookingRequest(customer, showtime, quantity);
    }

    private MockHttpServletRequestBuilder bookingRequest(long customer, long showtimeId, int quantity) {
        return post("/api/bookings").contentType("application/json").content("""
                {"customerId":%d,"showtimeId":%d,"quantity":%d}
                """.formatted(customer, showtimeId, quantity));
    }

    private List<Integer> concurrentStatuses(List<MockHttpServletRequestBuilder> requests) throws Exception {
        return concurrentResponses(requests).stream().map(MockHttpServletResponse::getStatus).toList();
    }

    private List<MockHttpServletResponse> concurrentResponses(List<MockHttpServletRequestBuilder> requests) throws Exception {
        var executor = Executors.newFixedThreadPool(requests.size());
        var start = new CountDownLatch(1);
        var futures = new ArrayList<Future<MockHttpServletResponse>>();
        try {
            for (var request : requests) {
                futures.add(executor.submit(() -> {
                    start.await();
                    return mvc.perform(request).andReturn().getResponse();
                }));
            }
            start.countDown();
            var responses = new ArrayList<MockHttpServletResponse>();
            for (var future : futures) {
                responses.add(future.get(15, TimeUnit.SECONDS));
            }
            return responses;
        } finally {
            executor.shutdownNow();
        }
    }

    private void assertState(int seats, int bookings, int confirmedTickets) {
        assertEquals(seats, jdbc.queryForObject(
                "SELECT available_seats FROM showtimes WHERE id=?", Integer.class, showtime));
        assertEquals(bookings, jdbc.queryForObject(
                "SELECT COUNT(*) FROM bookings WHERE showtime_id=?", Integer.class, showtime));
        assertEquals(confirmedTickets, jdbc.queryForObject("""
                SELECT COALESCE(SUM(quantity), 0) FROM bookings
                WHERE showtime_id=? AND status='CONFIRMED'
                """, Integer.class, showtime));
        assertEquals(0, jdbc.queryForObject("""
                SELECT COUNT(*) FROM bookings WHERE showtime_id=? AND status='CONFIRMED'
                AND (payment_ref IS NULL OR TRIM(payment_ref)='')
                """, Integer.class, showtime));
    }
}
