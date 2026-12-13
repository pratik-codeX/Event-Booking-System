package com.incubyte.ticketbooking.exception;

import com.incubyte.ticketbooking.auth.EmailAlreadyRegisteredException;
import com.incubyte.ticketbooking.auth.InvalidCredentialsException;
import com.incubyte.ticketbooking.booking.BookingAlreadyCancelledException;
import com.incubyte.ticketbooking.booking.BookingNotFoundException;
import com.incubyte.ticketbooking.booking.EventAlreadyStartedException;
import com.incubyte.ticketbooking.booking.InsufficientSeatsException;
import com.incubyte.ticketbooking.booking.UnauthorizedBookingAccessException;
import com.incubyte.ticketbooking.event.EventCodeAlreadyExistsException;
import com.incubyte.ticketbooking.event.EventHasBookingsException;
import com.incubyte.ticketbooking.event.EventNotFoundException;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, Object>> handleValidationErrors(MethodArgumentNotValidException ex) {
        Map<String, String> fieldErrors = new LinkedHashMap<>();
        ex.getBindingResult().getFieldErrors().forEach(error ->
                fieldErrors.put(error.getField(), error.getDefaultMessage()));

        String message = fieldErrors.values().stream().findFirst().orElse("Validation failed");
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(Map.of("message", message, "errors", fieldErrors));
    }

    @ExceptionHandler({
            IllegalArgumentException.class,
            EventAlreadyStartedException.class
    })
    public ResponseEntity<Map<String, String>> handleBadRequest(RuntimeException ex) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(Map.of("message", ex.getMessage()));
    }

    @ExceptionHandler(InvalidCredentialsException.class)
    public ResponseEntity<Map<String, String>> handleUnauthorized(InvalidCredentialsException ex) {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(Map.of("message", ex.getMessage()));
    }

    @ExceptionHandler(UnauthorizedBookingAccessException.class)
    public ResponseEntity<Map<String, String>> handleForbidden(UnauthorizedBookingAccessException ex) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .body(Map.of("message", ex.getMessage()));
    }

    @ExceptionHandler({
            EventNotFoundException.class,
            BookingNotFoundException.class
    })
    public ResponseEntity<Map<String, String>> handleNotFound(RuntimeException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(Map.of("message", ex.getMessage()));
    }

    @ExceptionHandler({
            EmailAlreadyRegisteredException.class,
            EventCodeAlreadyExistsException.class,
            EventHasBookingsException.class,
            InsufficientSeatsException.class,
            BookingAlreadyCancelledException.class
    })
    public ResponseEntity<Map<String, String>> handleConflict(RuntimeException ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(Map.of("message", ex.getMessage()));
    }
}
