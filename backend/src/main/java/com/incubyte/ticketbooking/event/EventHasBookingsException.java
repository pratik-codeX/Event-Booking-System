package com.incubyte.ticketbooking.event;

public class EventHasBookingsException extends RuntimeException {

    public EventHasBookingsException(String message) {
        super(message);
    }
}
