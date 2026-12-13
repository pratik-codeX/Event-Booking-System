package com.incubyte.ticketbooking.event;

import com.incubyte.ticketbooking.event.dto.EventSearchCriteria;
import jakarta.persistence.criteria.Predicate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import org.springframework.data.jpa.domain.Specification;

public final class EventSpecifications {

    private EventSpecifications() {
    }

    public static Specification<Event> matching(EventSearchCriteria criteria) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            if (criteria.upcomingOnly()) {
                predicates.add(cb.greaterThan(root.get("eventDateTime"), LocalDateTime.now()));
            }
            if (hasText(criteria.name())) {
                predicates.add(cb.like(cb.lower(root.get("name")), "%" + criteria.name().trim().toLowerCase() + "%"));
            }
            if (hasText(criteria.venue())) {
                predicates.add(cb.like(cb.lower(root.get("venue")), "%" + criteria.venue().trim().toLowerCase() + "%"));
            }
            if (hasText(criteria.category())) {
                predicates.add(cb.like(cb.lower(root.get("category")), "%" + criteria.category().trim().toLowerCase() + "%"));
            }
            if (criteria.startDate() != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("eventDateTime"), criteria.startDate()));
            }
            if (criteria.endDate() != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("eventDateTime"), criteria.endDate()));
            }
            if (criteria.minPrice() != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("ticketPrice"), criteria.minPrice()));
            }
            if (criteria.maxPrice() != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("ticketPrice"), criteria.maxPrice()));
            }

            return cb.and(predicates.toArray(Predicate[]::new));
        };
    }

    private static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }
}
