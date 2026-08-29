package com.bookingsystem.specification;

import com.bookingsystem.entity.Reservation;
import com.bookingsystem.entity.ReservationStatus;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
public final class ReservationSpecification {

    private ReservationSpecification() {
    }

    public static Specification<Reservation> withFilters(ReservationStatus status,
                                                           BigDecimal minPrice,
                                                           BigDecimal maxPrice,
                                                           Long ownerUserId) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            if (minPrice != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("price"), minPrice));
            }
            if (maxPrice != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("price"), maxPrice));
            }
            if (ownerUserId != null) {
                predicates.add(cb.equal(root.get("user").get("id"), ownerUserId));
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }
}
