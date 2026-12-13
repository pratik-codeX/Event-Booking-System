
package com.incubyte.ticketbooking.event;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface EventRepository extends JpaRepository<Event, Long>, JpaSpecificationExecutor<Event>
{
     boolean existsByEventCode(String eventCode);
     boolean existsByEventCodeAndIdNot(String eventCode, Long id);
     List<Event> findByEventDateTimeAfterOrderByEventDateTimeAsc(LocalDateTime dateTime);

     @Modifying(flushAutomatically = true)
     @Query("""
         UPDATE Event e
         SET e.seatsAvailable = e.seatsAvailable - :ticketCount
         WHERE e.id = :eventId
           AND e.seatsAvailable >= :ticketCount
     """)
     int allocateSeats(@Param("eventId") Long eventId, @Param("ticketCount") int ticketCount);

     @Modifying(flushAutomatically = true)
     @Query("""
         UPDATE Event e
         SET e.seatsAvailable = e.seatsAvailable + :ticketCount
         WHERE e.id = :eventId
     """)
     int restoreSeats(@Param("eventId") Long eventId, @Param("ticketCount") int ticketCount);
}
