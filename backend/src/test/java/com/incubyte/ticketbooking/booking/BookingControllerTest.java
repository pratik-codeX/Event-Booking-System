package com.incubyte.ticketbooking.booking;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.incubyte.ticketbooking.auth.JwtService;
import com.incubyte.ticketbooking.booking.dto.BookingResponse;
import com.incubyte.ticketbooking.config.SecurityConfig;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(BookingController.class)
@Import(SecurityConfig.class)
class BookingControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private BookingService bookingService;

    @MockitoBean
    private CancellationService cancellationService;

    @MockitoBean
    private JwtService jwtService;

    @Test
    void shouldReturnCreatedWhenAuthenticatedUserBooksValidTickets() throws Exception {
        mockAuthenticatedUser(42L, "USER", "valid-token");

        BookingResponse response = new BookingResponse(
                101L,
                10L,
                "EVT-10",
                "Rock Night",
                "Pune",
                LocalDateTime.of(2027, 2, 15, 18, 0),
                2,
                new BigDecimal("500.00"),
                new BigDecimal("1000.00"),
                LocalDateTime.of(2027, 1, 10, 12, 30),
                BookingStatus.CONFIRMED
        );
        when(bookingService.bookTicket(10L, 2, 42L)).thenReturn(response);

        mockMvc.perform(post("/api/events/10/book")
                        .header("Authorization", "Bearer valid-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "tickets": 2
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.bookingId").value(101))
                .andExpect(jsonPath("$.totalPrice").value(1000.00))
                .andExpect(jsonPath("$.status").value("CONFIRMED"));

        verify(bookingService).bookTicket(10L, 2, 42L);
    }

    @Test
    void shouldReturnBadRequestWhenTicketCountIsZero() throws Exception {
        mockAuthenticatedUser(42L, "USER", "valid-token");

        mockMvc.perform(post("/api/events/10/book")
                        .header("Authorization", "Bearer valid-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "tickets": 0
                                }
                                """))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(bookingService);
    }

    @Test
    void shouldReturnConflictWhenInsufficientSeatsAvailable() throws Exception {
        mockAuthenticatedUser(42L, "USER", "valid-token");
        when(bookingService.bookTicket(10L, 5, 42L))
                .thenThrow(new InsufficientSeatsException("Not enough seats available"));

        mockMvc.perform(post("/api/events/10/book")
                        .header("Authorization", "Bearer valid-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "tickets": 5
                                }
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Not enough seats available"));
    }

    @Test
    void shouldReturnUnauthorizedWhenBookingWithoutJwt() throws Exception {
        mockMvc.perform(post("/api/events/10/book")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "tickets": 1
                                }
                                """))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(bookingService);
    }

    @Test
    void shouldReturnBookingsForAuthenticatedUser() throws Exception {
        mockAuthenticatedUser(42L, "USER", "valid-token");
        BookingResponse response = new BookingResponse(
                101L,
                10L,
                "EVT-10",
                "Rock Night",
                "Pune",
                LocalDateTime.of(2027, 2, 15, 18, 0),
                2,
                new BigDecimal("500.00"),
                new BigDecimal("1000.00"),
                LocalDateTime.of(2027, 1, 10, 12, 30),
                BookingStatus.CONFIRMED
        );
        when(bookingService.getMyBookings(42L)).thenReturn(List.of(response));

        mockMvc.perform(get("/api/bookings/me")
                        .header("Authorization", "Bearer valid-token"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].bookingId").value(101))
                .andExpect(jsonPath("$[0].eventCode").value("EVT-10"));

        verify(bookingService).getMyBookings(42L);
    }

    @Test
    void shouldCancelOwnedBookingForAuthenticatedUser() throws Exception {
        mockAuthenticatedUser(42L, "USER", "valid-token");
        BookingResponse cancelled = new BookingResponse(
                101L,
                10L,
                "EVT-10",
                "Rock Night",
                "Pune",
                LocalDateTime.of(2027, 2, 15, 18, 0),
                2,
                new BigDecimal("500.00"),
                new BigDecimal("1000.00"),
                LocalDateTime.of(2027, 1, 10, 12, 30),
                BookingStatus.CANCELLED
        );
        when(cancellationService.cancelBooking(101L, 42L)).thenReturn(cancelled);

        mockMvc.perform(post("/api/bookings/101/cancel")
                        .header("Authorization", "Bearer valid-token"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));

        verify(cancellationService).cancelBooking(101L, 42L);
    }

    @Test
    void shouldReturnForbiddenWhenCancellingAnotherUsersBooking() throws Exception {
        mockAuthenticatedUser(42L, "USER", "valid-token");
        when(cancellationService.cancelBooking(101L, 42L))
                .thenThrow(new UnauthorizedBookingAccessException("You are not authorized to cancel this booking"));

        mockMvc.perform(post("/api/bookings/101/cancel")
                        .header("Authorization", "Bearer valid-token"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value("You are not authorized to cancel this booking"));
    }

    private void mockAuthenticatedUser(Long userId, String role, String token) {
        when(jwtService.extractUserId(token)).thenReturn(userId.toString());
        when(jwtService.extractRole(token)).thenReturn(role);
    }
}
