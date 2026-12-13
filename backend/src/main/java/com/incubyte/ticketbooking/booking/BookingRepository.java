package com.incubyte.ticketbooking.booking;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface BookingRepository extends JpaRepository<Booking, Long> {

    @EntityGraph(attributePaths = {"event"})
    List<Booking> findByUserIdOrderByBookedAtDesc(Long userId);

    @Query("""
        SELECT b
        FROM Booking b
        JOIN FETCH b.event
        JOIN FETCH b.user
        WHERE b.id = :bookingId
    """)
    Optional<Booking> findByIdWithEventAndUser(@Param("bookingId") Long bookingId);

    @Modifying(flushAutomatically = true)
    @Query("""
        UPDATE Booking b
        SET b.status = com.incubyte.ticketbooking.booking.BookingStatus.CANCELLED
        WHERE b.id = :bookingId
          AND b.user.id = :userId
          AND b.status = com.incubyte.ticketbooking.booking.BookingStatus.CONFIRMED
    """)
    int markCancelledIfConfirmed(@Param("bookingId") Long bookingId, @Param("userId") Long userId);

    boolean existsByEventId(Long eventId);
}
