package com.yatraflow.admin.hotel.repository.specification;

import com.yatraflow.admin.hotel.dto.request.HotelSearchRequest;
import com.yatraflow.admin.hotel.entity.Hotel;
import com.yatraflow.admin.hotel.enums.HotelAmenity;

import jakarta.persistence.criteria.Predicate;

import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;
import java.util.List;

public final class HotelSpecification {

    private HotelSpecification() {
    }

    public static Specification<Hotel> filterHotels(HotelSearchRequest request) {

        return (root, query, criteriaBuilder) -> {

            List<Predicate> predicates = new ArrayList<>();

            // 1. Keyword Search
            if (request.getSearch() != null
                    && !request.getSearch().isBlank()) {

                String searchKeyword =
                        "%" + request.getSearch().trim().toLowerCase() + "%";

                predicates.add(
                        criteriaBuilder.or(
                                criteriaBuilder.like(
                                        criteriaBuilder.lower(root.<String>get("name")),
                                        searchKeyword
                                ),
                                criteriaBuilder.like(
                                        criteriaBuilder.lower(root.<String>get("hotelCode")),
                                        searchKeyword
                                ),
                                criteriaBuilder.like(
                                        criteriaBuilder.lower(root.<String>get("slug")),
                                        searchKeyword
                                ),
                                criteriaBuilder.like(
                                        criteriaBuilder.lower(root.<String>get("address")),
                                        searchKeyword
                                )
                        )
                );
            }

            // 2. Location Filter
            if (request.getLocationId() != null) {

                predicates.add(
                        criteriaBuilder.equal(
                                root.get("location").get("id"),
                                request.getLocationId()
                        )
                );
            }

            // 3. Category Filter
            if (request.getCategory() != null) {

                predicates.add(
                        criteriaBuilder.equal(
                                root.get("category"),
                                request.getCategory()
                        )
                );
            }

            // 4. Status Filter
            if (request.getStatus() != null) {

                predicates.add(
                        criteriaBuilder.equal(
                                root.get("status"),
                                request.getStatus()
                        )
                );
            }

            // 5. Active Filter
            if (request.getActive() != null) {

                predicates.add(
                        criteriaBuilder.equal(
                                root.get("active"),
                                request.getActive()
                        )
                );
            }

            // 6. Featured Filter
            if (request.getFeatured() != null) {

                predicates.add(
                        criteriaBuilder.equal(
                                root.get("featured"),
                                request.getFeatured()
                        )
                );
            }

            // 7. Minimum Star Rating
            if (request.getMinStarRating() != null) {

                predicates.add(
                        criteriaBuilder.greaterThanOrEqualTo(
                                root.get("starRating"),
                                request.getMinStarRating()
                        )
                );
            }

            // 8. Maximum Star Rating
            if (request.getMaxStarRating() != null) {

                predicates.add(
                        criteriaBuilder.lessThanOrEqualTo(
                                root.get("starRating"),
                                request.getMaxStarRating()
                        )
                );
            }

            // 9. Amenities Filter
            // Hotel must contain ALL requested amenities
            if (request.getAmenities() != null
                    && !request.getAmenities().isEmpty()) {

                for (HotelAmenity amenity : request.getAmenities()) {

                    predicates.add(
                            criteriaBuilder.isMember(
                                    amenity,
                                    root.get("amenities")
                            )
                    );
                }
            }

            // Combine all filters using AND
            return criteriaBuilder.and(
                    predicates.toArray(new Predicate[0])
            );
        };
    }
}