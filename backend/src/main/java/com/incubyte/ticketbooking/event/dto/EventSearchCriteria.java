package com.incubyte.ticketbooking.event.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record EventSearchCriteria(
        String name,
        String venue,
        String category,
        LocalDateTime startDate,
        LocalDateTime endDate,
        BigDecimal minPrice,
        BigDecimal maxPrice,
        boolean upcomingOnly
) {
}
