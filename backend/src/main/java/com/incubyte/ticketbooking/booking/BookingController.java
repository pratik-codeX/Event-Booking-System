package com.incubyte.ticketbooking.booking;

import com.incubyte.ticketbooking.booking.dto.BookTicketRequest;
import com.incubyte.ticketbooking.booking.dto.BookingResponse;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class BookingController {

    private final BookingService bookingService;
    private final CancellationService cancellationService;

    public BookingController(
            BookingService bookingService,
            CancellationService cancellationService) {
        this.bookingService = bookingService;
        this.cancellationService = cancellationService;
    }

    @PostMapping("/events/{id}/book")
    public ResponseEntity<BookingResponse> bookTickets(
            @PathVariable Long id,
            @Valid @RequestBody BookTicketRequest request,
            Authentication authentication) {
        Long userId = extractUserId(authentication);
        BookingResponse response = bookingService.bookTicket(id, request.tickets(), userId);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/bookings/me")
    public ResponseEntity<List<BookingResponse>> getMyBookings(Authentication authentication) {
        Long userId = extractUserId(authentication);
        return ResponseEntity.ok(bookingService.getMyBookings(userId));
    }

    @PostMapping("/bookings/{id}/cancel")
    public ResponseEntity<BookingResponse> cancelBooking(
            @PathVariable Long id,
            Authentication authentication) {
        Long userId = extractUserId(authentication);
        return ResponseEntity.ok(cancellationService.cancelBooking(id, userId));
    }

    private Long extractUserId(Authentication authentication) {
        return Long.parseLong(authentication.getName());
    }
}
