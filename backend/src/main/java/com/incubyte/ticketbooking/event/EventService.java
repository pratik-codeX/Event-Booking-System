package com.incubyte.ticketbooking.event;

import java.time.LocalDateTime;

import org.springframework.stereotype.Service;

import com.incubyte.ticketbooking.event.dto.CreateEventRequest;
import java.util.List;

@Service
public class EventService {

    private final EventRepository eventRepository;

    public EventService(EventRepository eventRepository) {
        this.eventRepository = eventRepository;
    }

    public Event createEvent(CreateEventRequest request) {

        if (eventRepository.existsByEventCode(request.eventCode())) {
         throw new EventCodeAlreadyExistsException(
            "Event code already exists"
        );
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

        return eventRepository.save(event);
    }

    public List<Event> getAllUpcomingEvents() 
    {
        return eventRepository.findByEventDateTimeAfter(LocalDateTime.now());
    }
}