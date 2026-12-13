
package com.incubyte.ticketbooking.event;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import com.incubyte.ticketbooking.event.dto.CreateEventRequest;

import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.ExceptionHandler;

@RestController
@RequestMapping("/api/events")
public class EventController {

    private final EventService eventService;

    public EventController(EventService eventService) {
        this.eventService = eventService;
    }

    @PostMapping
    public ResponseEntity<Event> createEvent(
            @Valid @RequestBody CreateEventRequest request) {

        Event event = eventService.createEvent(request);

        return ResponseEntity.status(HttpStatus.CREATED).body(event);
    }

    @GetMapping
    public ResponseEntity<List<Event>> getAllUpcomingEvents() 
    {
        return ResponseEntity.ok(eventService.getAllUpcomingEvents());
    }

    @ExceptionHandler(EventCodeAlreadyExistsException.class)
    public ResponseEntity<String> handleDuplicateEventCode(
            EventCodeAlreadyExistsException exception) {

        return ResponseEntity
                .status(HttpStatus.CONFLICT)
                .body(exception.getMessage());
    }
}
