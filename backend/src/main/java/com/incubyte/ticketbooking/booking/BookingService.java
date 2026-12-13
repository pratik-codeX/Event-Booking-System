package com.incubyte.ticketbooking.booking;

import com.incubyte.ticketbooking.auth.InvalidCredentialsException;
import com.incubyte.ticketbooking.booking.dto.BookingResponse;
import com.incubyte.ticketbooking.event.Event;
import com.incubyte.ticketbooking.event.EventNotFoundException;
import com.incubyte.ticketbooking.event.EventRepository;
import com.incubyte.ticketbooking.user.User;
import com.incubyte.ticketbooking.user.UserRepository;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class BookingService {

    private final BookingRepository bookingRepository;
    private final EventRepository eventRepository;
    private final UserRepository userRepository;
    private final SeatAvailabilityService seatAvailabilityService;

    public BookingService(
            BookingRepository bookingRepository,
            EventRepository eventRepository,
            UserRepository userRepository,
            SeatAvailabilityService seatAvailabilityService) {
        this.bookingRepository = bookingRepository;
        this.eventRepository = eventRepository;
        this.userRepository = userRepository;
        this.seatAvailabilityService = seatAvailabilityService;
    }

    @Transactional
    public BookingResponse bookTicket(Long eventId, Integer ticketCount, Long userId) {
        if (ticketCount == null || ticketCount < 1) {
            throw new IllegalArgumentException("Ticket count must be at least 1");
        }

        Event event = eventRepository.findById(eventId)
                .orElseThrow(() -> new EventNotFoundException("Event not found with id: " + eventId));

        if (!event.getEventDateTime().isAfter(LocalDateTime.now())) {
            throw new EventAlreadyStartedException("Cannot book tickets for an event that has already started");
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new InvalidCredentialsException("Authenticated user not found"));

        seatAvailabilityService.allocateSeats(eventId, ticketCount);

        BigDecimal unitPrice = event.getTicketPrice();
        BigDecimal totalPrice = unitPrice.multiply(BigDecimal.valueOf(ticketCount));

        Booking booking = new Booking(
                user,
                event,
                ticketCount,
                unitPrice,
                totalPrice,
                LocalDateTime.now(),
                BookingStatus.CONFIRMED
        );

        Booking savedBooking = bookingRepository.save(booking);
        return BookingResponse.from(savedBooking);
    }

    @Transactional(readOnly = true)
    public List<BookingResponse> getMyBookings(Long userId) {
        return bookingRepository.findByUserIdOrderByBookedAtDesc(userId)
                .stream()
                .map(BookingResponse::from)
                .toList();
    }
}
