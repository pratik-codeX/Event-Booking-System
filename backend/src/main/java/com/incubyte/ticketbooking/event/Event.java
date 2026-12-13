
package com.incubyte.ticketbooking.event;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import jakarta.persistence.*;

@Entity
@Table(name = "events")
public class Event {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String eventCode;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false)
    private String venue;

    @Column(nullable = false)
    private String category;

    @Column(nullable = false)
    private LocalDateTime eventDateTime;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal ticketPrice;

    @Column(nullable = false)
    private Integer seatsAvailable;

    // Required by JPA
    protected Event() {
    }

    // Constructor for creating an event
    public Event(
            String eventCode,
            String name,
            String venue,
            String category,
            LocalDateTime eventDateTime,
            BigDecimal ticketPrice,
            Integer seatsAvailable) {

        this.eventCode = eventCode;
        this.name = name;
        this.venue = venue;
        this.category = category;
        this.eventDateTime = eventDateTime;
        this.ticketPrice = ticketPrice;
        this.seatsAvailable = seatsAvailable;
    }

    // Getters
    public Long getId() {
        return id;
    }

    public String getEventCode() {
        return eventCode;
    }

    public String getName() {
        return name;
    }

    public String getVenue() {
        return venue;
    }

    public String getCategory() {
        return category;
    }

    public LocalDateTime getEventDateTime() {
        return eventDateTime;
    }

    public BigDecimal getTicketPrice() {
        return ticketPrice;
    }

    public Integer getSeatsAvailable() {
        return seatsAvailable;
    }

    // Controlled seat management
    public void addSeats(Integer seats) 
    {
        if (seats == null || seats <= 0) {
            throw new IllegalArgumentException(
                    "Number of seats must be greater than zero"
            );
        }

        this.seatsAvailable += seats;
    }

    public void updateDetails(
            String eventCode,
            String name,
            String venue,
            String category,
            LocalDateTime eventDateTime,
            BigDecimal ticketPrice,
            Integer seatsAvailable) {
        if (seatsAvailable == null || seatsAvailable < 0) {
            throw new IllegalArgumentException("Available seats cannot be negative");
        }
        if (ticketPrice == null || ticketPrice.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Ticket price must be greater than zero");
        }

        this.eventCode = eventCode;
        this.name = name;
        this.venue = venue;
        this.category = category;
        this.eventDateTime = eventDateTime;
        this.ticketPrice = ticketPrice;
        this.seatsAvailable = seatsAvailable;
    }
}
