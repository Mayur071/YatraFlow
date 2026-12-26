
package com.yatraflow.customer.hotel.booking.repository.specification;

import com.yatraflow.customer.hotel.booking.dto.request.HotelBookingSearchRequest;
import com.yatraflow.customer.hotel.booking.entity.HotelBooking;

import jakarta.persistence.criteria.Predicate;

import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class HotelBookingSpecification {

    private HotelBookingSpecification() {
        throw new UnsupportedOperationException(
                "Utility class cannot be instantiated."
        );
    }

    public static Specification<HotelBooking> withFilters(
            Long userId,
            HotelBookingSearchRequest request
    ) {

        return (root, query, criteriaBuilder) -> {

            List<Predicate> predicates = new ArrayList<>();

            // Mandatory security boundary.
            predicates.add(
                    criteriaBuilder.equal(
                            root.get("user").get("id"),
                            userId
                    )
            );

            if (request.getBookingReference() != null
                    && !request.getBookingReference().isBlank()) {

                String reference = request.getBookingReference()
                        .trim()
                        .toLowerCase(Locale.ROOT);

                predicates.add(
                        criteriaBuilder.like(
                                criteriaBuilder.lower(
                                        root.get("bookingReference")
                                ),
                                "%" + reference + "%"
                        )
                );
            }

            if (request.getStatus() != null) {

                predicates.add(
                        criteriaBuilder.equal(
                                root.get("bookingStatus"),
                                request.getStatus()
                        )
                );
            }

            if (request.getCheckInFrom() != null) {

                predicates.add(
                        criteriaBuilder.greaterThanOrEqualTo(
                                root.get("checkInDate"),
                                request.getCheckInFrom()
                        )
                );
            }

            if (request.getCheckInTo() != null) {

                predicates.add(
                        criteriaBuilder.lessThanOrEqualTo(
                                root.get("checkInDate"),
                                request.getCheckInTo()
                        )
                );
            }

            if (request.getCheckOutFrom() != null) {

                predicates.add(
                        criteriaBuilder.greaterThanOrEqualTo(
                                root.get("checkOutDate"),
                                request.getCheckOutFrom()
                        )
                );
            }

            if (request.getCheckOutTo() != null) {

                predicates.add(
                        criteriaBuilder.lessThanOrEqualTo(
                                root.get("checkOutDate"),
                                request.getCheckOutTo()
                        )
                );
            }

            return criteriaBuilder.and(
                    predicates.toArray(new Predicate[0])
            );
        };
    }
}
