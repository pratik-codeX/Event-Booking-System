package com.incubyte.ticketbooking.event;

public class EventCodeAlreadyExistsException extends RuntimeException {

    public EventCodeAlreadyExistsException(String message) {
        super(message);
    }
}