package com.incubyte.ticketbooking.booking;

import com.incubyte.ticketbooking.event.EventNotFoundException;
import com.incubyte.ticketbooking.event.EventRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SeatAvailabilityService {

    private final EventRepository eventRepository;

    public SeatAvailabilityService(EventRepository eventRepository) {
        this.eventRepository = eventRepository;
    }

    @Transactional
    public void allocateSeats(Long eventId, Integer ticketCount) {
        if (ticketCount == null || ticketCount < 1) {
            throw new IllegalArgumentException("Ticket count must be at least 1");
        }

        int updatedRows = eventRepository.allocateSeats(eventId, ticketCount);
        if (updatedRows == 0) {
            throw new InsufficientSeatsException("Not enough seats available");
        }
    }

    @Transactional
    public void restoreSeats(Long eventId, Integer ticketCount) {
        if (ticketCount == null || ticketCount < 1) {
            throw new IllegalArgumentException("Ticket count must be at least 1");
        }

        int updatedRows = eventRepository.restoreSeats(eventId, ticketCount);
        if (updatedRows == 0) {
            throw new EventNotFoundException("Event not found with id: " + eventId);
        }
    }
}
