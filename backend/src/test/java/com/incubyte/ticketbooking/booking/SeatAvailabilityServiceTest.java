package com.incubyte.ticketbooking.booking;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.incubyte.ticketbooking.event.EventNotFoundException;
import com.incubyte.ticketbooking.event.EventRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class SeatAvailabilityServiceTest {

    @Mock
    private EventRepository eventRepository;

    @InjectMocks
    private SeatAvailabilityService seatAvailabilityService;

    @Test
    void shouldAllocateSeatsWhenSufficientSeatsAreAvailable() {
        when(eventRepository.allocateSeats(10L, 3)).thenReturn(1);

        assertDoesNotThrow(() -> seatAvailabilityService.allocateSeats(10L, 3));

        verify(eventRepository).allocateSeats(10L, 3);
    }

    @Test
    void shouldThrowInsufficientSeatsWhenConditionalUpdateAffectsZeroRows() {
        when(eventRepository.allocateSeats(10L, 5)).thenReturn(0);

        assertThrows(InsufficientSeatsException.class,
                () -> seatAvailabilityService.allocateSeats(10L, 5));

        verify(eventRepository).allocateSeats(10L, 5);
    }

    @Test
    void shouldRejectZeroOrNegativeSeatAllocation() {
        assertThrows(IllegalArgumentException.class,
                () -> seatAvailabilityService.allocateSeats(10L, 0));
        assertThrows(IllegalArgumentException.class,
                () -> seatAvailabilityService.allocateSeats(10L, -2));

        verifyNoInteractions(eventRepository);
    }

    @Test
    void shouldRestoreSeatsForExistingEvent() {
        when(eventRepository.restoreSeats(10L, 2)).thenReturn(1);

        assertDoesNotThrow(() -> seatAvailabilityService.restoreSeats(10L, 2));

        verify(eventRepository).restoreSeats(10L, 2);
    }

    @Test
    void shouldThrowEventNotFoundWhenRestoringSeatsForMissingEvent() {
        when(eventRepository.restoreSeats(99L, 2)).thenReturn(0);

        assertThrows(EventNotFoundException.class,
                () -> seatAvailabilityService.restoreSeats(99L, 2));
    }
}
