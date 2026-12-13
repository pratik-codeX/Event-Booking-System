
package com.incubyte.ticketbooking.event;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface EventRepository extends JpaRepository<Event, Long> 
{
     boolean existsByEventCode(String eventCode);
     List<Event> findByEventDateTimeAfter(LocalDateTime dateTime);
}
