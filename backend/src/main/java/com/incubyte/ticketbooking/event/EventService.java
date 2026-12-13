package com.incubyte.ticketbooking.event;

import com.incubyte.ticketbooking.booking.BookingRepository;
import com.incubyte.ticketbooking.event.dto.CreateEventRequest;
import com.incubyte.ticketbooking.event.dto.EventResponse;
import com.incubyte.ticketbooking.event.dto.EventSearchCriteria;
import com.incubyte.ticketbooking.event.dto.UpdateEventRequest;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class EventService {

    private final EventRepository eventRepository;
    private final BookingRepository bookingRepository;

    public EventService(
            EventRepository eventRepository,
            BookingRepository bookingRepository) {
        this.eventRepository = eventRepository;
        this.bookingRepository = bookingRepository;
    }

    @Transactional
    public EventResponse createEvent(CreateEventRequest request) {
        if (eventRepository.existsByEventCode(request.eventCode())) {
            throw new EventCodeAlreadyExistsException("Event code already exists");
        }

        Event event = new Event(
                request.eventCode(),
                request.name(),
                request.venue(),
                request.category(),
                request.eventDateTime(),
                request.ticketPrice(),
                request.seatsAvailable()
        );

        return EventResponse.from(eventRepository.save(event));
    }

    @Transactional(readOnly = true)
    public List<EventResponse> getAllUpcomingEvents() {
        return eventRepository.findByEventDateTimeAfterOrderByEventDateTimeAsc(LocalDateTime.now())
                .stream()
                .map(EventResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<EventResponse> searchEvents(EventSearchCriteria criteria) {
        if (criteria.minPrice() != null
                && criteria.maxPrice() != null
                && criteria.minPrice().compareTo(criteria.maxPrice()) > 0) {
            throw new IllegalArgumentException("Minimum price cannot exceed maximum price");
        }
        if (criteria.startDate() != null
                && criteria.endDate() != null
                && criteria.startDate().isAfter(criteria.endDate())) {
            throw new IllegalArgumentException("Start date cannot be after end date");
        }

        return eventRepository.findAll(
                        EventSpecifications.matching(criteria),
                        Sort.by(Sort.Direction.ASC, "eventDateTime"))
                .stream()
                .map(EventResponse::from)
                .toList();
    }

    @Transactional
    public EventResponse updateEvent(Long eventId, UpdateEventRequest request) {
        Event event = eventRepository.findById(eventId)
                .orElseThrow(() -> new EventNotFoundException("Event not found with id: " + eventId));

        if (eventRepository.existsByEventCodeAndIdNot(request.eventCode(), eventId)) {
            throw new EventCodeAlreadyExistsException("Event code already exists");
        }

        event.updateDetails(
                request.eventCode(),
                request.name(),
                request.venue(),
                request.category(),
                request.eventDateTime(),
                request.ticketPrice(),
                request.seatsAvailable()
        );

        return EventResponse.from(eventRepository.save(event));
    }

    @Transactional
    public void deleteEvent(Long eventId) {
        Event event = eventRepository.findById(eventId)
                .orElseThrow(() -> new EventNotFoundException("Event not found with id: " + eventId));

        if (bookingRepository.existsByEventId(eventId)) {
            throw new EventHasBookingsException("Cannot delete event with existing bookings");
        }

        eventRepository.delete(event);
    }

    @Transactional
    public EventResponse addSeats(Long eventId, Integer seats) {
        Event event = eventRepository.findById(eventId)
                .orElseThrow(() -> new EventNotFoundException("Event not found with id: " + eventId));

        event.addSeats(seats);
        return EventResponse.from(eventRepository.save(event));
    }
}
