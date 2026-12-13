package com.incubyte.ticketbooking.booking;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.incubyte.ticketbooking.booking.dto.BookingResponse;
import com.incubyte.ticketbooking.event.Event;
import com.incubyte.ticketbooking.event.EventNotFoundException;
import com.incubyte.ticketbooking.event.EventRepository;
import com.incubyte.ticketbooking.user.Role;
import com.incubyte.ticketbooking.user.User;
import com.incubyte.ticketbooking.user.UserRepository;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class BookingServiceTest {

    @Mock
    private BookingRepository bookingRepository;

    @Mock
    private EventRepository eventRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private SeatAvailabilityService seatAvailabilityService;

    @InjectMocks
    private BookingService bookingService;

    @Test
    void shouldBookTicketsSuccessfullyAndStorePriceSnapshot() {
        Long userId = 1L;
        Long eventId = 10L;
        User user = createUser(userId, "buyer@example.com");
        Event event = createEvent(eventId, LocalDateTime.now().plusDays(5), new BigDecimal("499.50"), 20);

        when(eventRepository.findById(eventId)).thenReturn(Optional.of(event));
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(bookingRepository.save(any(Booking.class))).thenAnswer(invocation -> {
            Booking saved = invocation.getArgument(0);
            ReflectionTestUtils.setField(saved, "id", 101L);
            return saved;
        });

        BookingResponse response = bookingService.bookTicket(eventId, 3, userId);

        verify(seatAvailabilityService).allocateSeats(eventId, 3);

        ArgumentCaptor<Booking> bookingCaptor = ArgumentCaptor.forClass(Booking.class);
        verify(bookingRepository).save(bookingCaptor.capture());

        Booking savedBooking = bookingCaptor.getValue();
        assertEquals(user, savedBooking.getUser());
        assertEquals(event, savedBooking.getEvent());
        assertEquals(3, savedBooking.getTicketCount());
        assertEquals(new BigDecimal("499.50"), savedBooking.getTicketPriceAtBooking());
        assertEquals(new BigDecimal("1498.50"), savedBooking.getTotalPrice());
        assertEquals(BookingStatus.CONFIRMED, savedBooking.getStatus());
        assertNotNull(savedBooking.getBookedAt());

        assertEquals(101L, response.bookingId());
        assertEquals(eventId, response.eventId());
        assertEquals(3, response.ticketCount());
        assertEquals(new BigDecimal("499.50"), response.ticketPriceAtBooking());
        assertEquals(new BigDecimal("1498.50"), response.totalPrice());
        assertEquals(BookingStatus.CONFIRMED, response.status());
    }

    @Test
    void shouldRejectBookingWhenTicketCountIsZeroOrNegative() {
        assertThrows(IllegalArgumentException.class,
                () -> bookingService.bookTicket(10L, 0, 1L));
        assertThrows(IllegalArgumentException.class,
                () -> bookingService.bookTicket(10L, -1, 1L));

        verifyNoInteractions(eventRepository, userRepository, seatAvailabilityService, bookingRepository);
    }

    @Test
    void shouldThrowEventNotFoundWhenBookingMissingEvent() {
        when(eventRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(EventNotFoundException.class,
                () -> bookingService.bookTicket(99L, 2, 1L));

        verifyNoInteractions(seatAvailabilityService, bookingRepository);
    }

    @Test
    void shouldRejectBookingForPastEvent() {
        Long eventId = 10L;
        Event pastEvent = createEvent(eventId, LocalDateTime.now().minusHours(2), new BigDecimal("300.00"), 15);
        when(eventRepository.findById(eventId)).thenReturn(Optional.of(pastEvent));

        assertThrows(EventAlreadyStartedException.class,
                () -> bookingService.bookTicket(eventId, 2, 1L));

        verifyNoInteractions(seatAvailabilityService, bookingRepository);
    }

    @Test
    void shouldNotSaveBookingWhenSeatsAreInsufficient() {
        Long userId = 1L;
        Long eventId = 10L;
        User user = createUser(userId, "buyer@example.com");
        Event event = createEvent(eventId, LocalDateTime.now().plusDays(2), new BigDecimal("500.00"), 1);

        when(eventRepository.findById(eventId)).thenReturn(Optional.of(event));
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        doThrow(new InsufficientSeatsException("Not enough seats available"))
                .when(seatAvailabilityService).allocateSeats(eventId, 2);

        assertThrows(InsufficientSeatsException.class,
                () -> bookingService.bookTicket(eventId, 2, userId));

        verify(bookingRepository, never()).save(any());
    }

    @Test
    void shouldReturnOnlyAuthenticatedUsersBookings() {
        Long userId = 1L;
        User user = createUser(userId, "buyer@example.com");
        Event event = createEvent(10L, LocalDateTime.now().plusDays(3), new BigDecimal("250.00"), 50);
        Booking booking = new Booking(
                user,
                event,
                2,
                new BigDecimal("250.00"),
                new BigDecimal("500.00"),
                LocalDateTime.now(),
                BookingStatus.CONFIRMED
        );
        ReflectionTestUtils.setField(booking, "id", 55L);

        when(bookingRepository.findByUserIdOrderByBookedAtDesc(userId)).thenReturn(List.of(booking));

        List<BookingResponse> responses = bookingService.getMyBookings(userId);

        assertEquals(1, responses.size());
        assertEquals(55L, responses.get(0).bookingId());
        assertEquals("EVT-10", responses.get(0).eventCode());
        verify(bookingRepository).findByUserIdOrderByBookedAtDesc(userId);
    }

    private User createUser(Long id, String email) {
        User user = new User(email, "hashed-pw", Role.USER);
        ReflectionTestUtils.setField(user, "id", id);
        return user;
    }

    private Event createEvent(Long id, LocalDateTime dateTime, BigDecimal price, int seats) {
        Event event = new Event("EVT-" + id, "Sample Event", "Pune", "CONCERT", dateTime, price, seats);
        ReflectionTestUtils.setField(event, "id", id);
        return event;
    }
}
