package com.incubyte.ticketbooking.booking;

import com.incubyte.ticketbooking.event.Event;
import com.incubyte.ticketbooking.user.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "bookings")
public class Booking {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "event_id", nullable = false)
    private Event event;

    @Column(nullable = false)
    private Integer ticketCount;

    @Column(name = "ticket_price_at_booking", nullable = false, precision = 10, scale = 2)
    private BigDecimal ticketPriceAtBooking;

    @Column(name = "total_price", nullable = false, precision = 10, scale = 2)
    private BigDecimal totalPrice;

    @Column(name = "booked_at", nullable = false)
    private LocalDateTime bookedAt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private BookingStatus status;

    protected Booking() {
    }

    public Booking(
            User user,
            Event event,
            Integer ticketCount,
            BigDecimal ticketPriceAtBooking,
            BigDecimal totalPrice,
            LocalDateTime bookedAt,
            BookingStatus status) {
        this.user = user;
        this.event = event;
        this.ticketCount = ticketCount;
        this.ticketPriceAtBooking = ticketPriceAtBooking;
        this.totalPrice = totalPrice;
        this.bookedAt = bookedAt;
        this.status = status;
    }

    public Long getId() {
        return id;
    }

    public User getUser() {
        return user;
    }

    public Event getEvent() {
        return event;
    }

    public Integer getTicketCount() {
        return ticketCount;
    }

    public BigDecimal getTicketPriceAtBooking() {
        return ticketPriceAtBooking;
    }

    public BigDecimal getTotalPrice() {
        return totalPrice;
    }

    public LocalDateTime getBookedAt() {
        return bookedAt;
    }

    public BookingStatus getStatus() {
        return status;
    }

    public void markCancelled() {
        this.status = BookingStatus.CANCELLED;
    }
}
