
package com.yatraflow.customer.hotel.specification;

import com.yatraflow.admin.hotel.entity.Hotel;
import com.yatraflow.admin.hotel.entity.HotelImage;
import com.yatraflow.admin.hotel.enums.HotelAmenity;
import com.yatraflow.admin.hotel.enums.HotelStatus;
import com.yatraflow.customer.hotel.dto.request.CustomerHotelSearchRequest;

import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;

import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;
import java.util.List;

public final class CustomerHotelSpecification {

    private CustomerHotelSpecification() {
    }

    public static Specification<Hotel> filterHotels(
            CustomerHotelSearchRequest request
    ) {
        return (root, query, cb) -> {

            List<Predicate> predicates = new ArrayList<>();

            // Only customer-visible hotels
            predicates.add(cb.isTrue(root.get("active")));

            predicates.add(
                    cb.equal(root.get("status"), HotelStatus.ACTIVE)
            );

            // Associated location must also be active
            var location = root.join("location", JoinType.INNER);

            predicates.add(cb.isTrue(location.get("active")));

            if (request.getDestination() != null
                    && !request.getDestination().isBlank()) {

                String keyword = "%"
                        + request.getDestination().trim().toLowerCase()
                        + "%";

                predicates.add(
                        cb.or(
                                cb.like(
                                        cb.lower(location.get("name")),
                                        keyword
                                ),
                                cb.like(
                                        cb.lower(location.get("displayName")),
                                        keyword
                                ),
                                cb.like(
                                        cb.lower(location.get("state")),
                                        keyword
                                ),
                                cb.like(
                                        cb.lower(location.get("country")),
                                        keyword
                                ),
                                cb.like(
                                        cb.lower(root.get("name")),
                                        keyword
                                )
                        )
                );
            }

            if (request.getLocationId() != null) {
                predicates.add(
                        cb.equal(
                                location.get("id"),
                                request.getLocationId()
                        )
                );
            }

            if (request.getCategory() != null) {
                predicates.add(
                        cb.equal(
                                root.get("category"),
                                request.getCategory()
                        )
                );
            }

            if (request.getMinStarRating() != null) {
                predicates.add(
                        cb.greaterThanOrEqualTo(
                                root.get("starRating"),
                                request.getMinStarRating()
                        )
                );
            }

            if (request.getMaxStarRating() != null) {
                predicates.add(
                        cb.lessThanOrEqualTo(
                                root.get("starRating"),
                                request.getMaxStarRating()
                        )
                );
            }

            if (request.getAmenities() != null
                    && !request.getAmenities().isEmpty()) {

                for (HotelAmenity amenity : request.getAmenities()) {
                    predicates.add(
                            cb.isMember(
                                    amenity,
                                    root.get("amenities")
                            )
                    );
                }
            }

            return cb.and(
                    predicates.toArray(new Predicate[0])
            );
        };
    }
}
