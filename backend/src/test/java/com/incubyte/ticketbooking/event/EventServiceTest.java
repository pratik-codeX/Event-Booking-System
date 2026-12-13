package com.incubyte.ticketbooking.event;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.incubyte.ticketbooking.booking.BookingRepository;
import com.incubyte.ticketbooking.event.dto.CreateEventRequest;
import com.incubyte.ticketbooking.event.dto.EventResponse;
import com.incubyte.ticketbooking.event.dto.EventSearchCriteria;
import com.incubyte.ticketbooking.event.dto.UpdateEventRequest;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class EventServiceTest {

    @Mock
    private EventRepository eventRepository;

    @Mock
    private BookingRepository bookingRepository;

    @InjectMocks
    private EventService eventService;

    @Test
    void shouldCreateEventSuccessfully() {
        LocalDateTime future = LocalDateTime.now().plusDays(10);
        CreateEventRequest request = new CreateEventRequest(
                "EVT-100", "Tech Summit", "Pune", "CONFERENCE",
                future, new BigDecimal("750.00"), 120
        );

        when(eventRepository.existsByEventCode("EVT-100")).thenReturn(false);
        when(eventRepository.save(any(Event.class))).thenAnswer(invocation -> {
            Event saved = invocation.getArgument(0);
            ReflectionTestUtils.setField(saved, "id", 1L);
            return saved;
        });

        EventResponse response = eventService.createEvent(request);

        assertEquals(1L, response.id());
        assertEquals("EVT-100", response.eventCode());
        assertEquals("Tech Summit", response.name());
        assertEquals(120, response.seatsAvailable());
        verify(eventRepository).save(any(Event.class));
    }

    @Test
    void shouldThrowExceptionWhenCreatingDuplicateEventCode() {
        CreateEventRequest request = new CreateEventRequest(
                "EVT-100", "Tech Summit", "Pune", "CONFERENCE",
                LocalDateTime.now().plusDays(10), new BigDecimal("750.00"), 120
        );
        when(eventRepository.existsByEventCode("EVT-100")).thenReturn(true);

        assertThrows(EventCodeAlreadyExistsException.class, () -> eventService.createEvent(request));
        verify(eventRepository, never()).save(any());
    }

    @Test
    void shouldUpdateEventSuccessfullyWhenKeepingSameEventCode() {
        Event existing = createEvent(1L, "EVT-100", "Old Name", 50);
        LocalDateTime newDate = LocalDateTime.now().plusDays(20);
        UpdateEventRequest request = new UpdateEventRequest(
                "EVT-100", "Updated Name", "Mumbai", "CONCERT",
                newDate, new BigDecimal("999.00"), 80
        );

        when(eventRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(eventRepository.existsByEventCodeAndIdNot("EVT-100", 1L)).thenReturn(false);
        when(eventRepository.save(existing)).thenReturn(existing);

        EventResponse response = eventService.updateEvent(1L, request);

        assertEquals("Updated Name", response.name());
        assertEquals("Mumbai", response.venue());
        assertEquals(new BigDecimal("999.00"), response.ticketPrice());
        assertEquals(80, response.seatsAvailable());
    }

    @Test
    void shouldThrowExceptionWhenUpdatingToDuplicateEventCodeOfAnotherEvent() {
        Event existing = createEvent(1L, "EVT-100", "Tech Summit", 50);
        UpdateEventRequest request = new UpdateEventRequest(
                "EVT-200", "Tech Summit", "Pune", "CONFERENCE",
                LocalDateTime.now().plusDays(15), new BigDecimal("500.00"), 50
        );

        when(eventRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(eventRepository.existsByEventCodeAndIdNot("EVT-200", 1L)).thenReturn(true);

        assertThrows(EventCodeAlreadyExistsException.class, () -> eventService.updateEvent(1L, request));
        verify(eventRepository, never()).save(any());
    }

    @Test
    void shouldThrowEventNotFoundWhenUpdatingMissingEvent() {
        UpdateEventRequest request = new UpdateEventRequest(
                "EVT-200", "Tech Summit", "Pune", "CONFERENCE",
                LocalDateTime.now().plusDays(15), new BigDecimal("500.00"), 50
        );
        when(eventRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(EventNotFoundException.class, () -> eventService.updateEvent(99L, request));
    }

    @Test
    void shouldDeleteEventWhenNoBookingsExist() {
        Event existing = createEvent(1L, "EVT-100", "Tech Summit", 50);
        when(eventRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(bookingRepository.existsByEventId(1L)).thenReturn(false);

        eventService.deleteEvent(1L);

        verify(eventRepository).delete(existing);
    }

    @Test
    void shouldRejectDeletionWhenEventHasBookings() {
        Event existing = createEvent(1L, "EVT-100", "Tech Summit", 50);
        when(eventRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(bookingRepository.existsByEventId(1L)).thenReturn(true);

        assertThrows(EventHasBookingsException.class, () -> eventService.deleteEvent(1L));
        verify(eventRepository, never()).delete(any(Event.class));
    }

    @Test
    void shouldAddSeatsToExistingEvent() {
        Event existing = createEvent(1L, "EVT-100", "Tech Summit", 50);
        when(eventRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(eventRepository.save(existing)).thenReturn(existing);

        EventResponse response = eventService.addSeats(1L, 25);

        assertEquals(75, response.seatsAvailable());
        verify(eventRepository).save(existing);
    }

    @Test
    void shouldThrowEventNotFoundWhenAddingSeatsToMissingEvent() {
        when(eventRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(EventNotFoundException.class, () -> eventService.addSeats(99L, 10));
    }

    @Test
    @SuppressWarnings("unchecked")
    void shouldSearchEventsUsingDynamicSpecification() {
        Event event = createEvent(1L, "EVT-100", "Jazz Night", 40);
        when(eventRepository.findAll(any(Specification.class), any(Sort.class)))
                .thenReturn(List.of(event));

        EventSearchCriteria criteria = new EventSearchCriteria(
                "Jazz",
                "Pune",
                "MUSIC",
                LocalDateTime.now().plusDays(1),
                LocalDateTime.now().plusDays(30),
                new BigDecimal("100.00"),
                new BigDecimal("1000.00"),
                true
        );

        List<EventResponse> results = eventService.searchEvents(criteria);

        assertEquals(1, results.size());
        assertEquals("EVT-100", results.get(0).eventCode());
        verify(eventRepository).findAll(any(Specification.class), any(Sort.class));
    }

    private Event createEvent(Long id, String code, String name, int seats) {
        Event event = new Event(
                code, name, "Pune", "CONFERENCE",
                LocalDateTime.now().plusDays(5), new BigDecimal("500.00"), seats
        );
        ReflectionTestUtils.setField(event, "id", id);
        return event;
    }
}
