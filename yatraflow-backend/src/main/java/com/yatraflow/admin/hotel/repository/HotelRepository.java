package com.yatraflow.admin.hotel.repository;

import com.yatraflow.admin.hotel.entity.Hotel;
import com.yatraflow.admin.hotel.enums.HotelStatus;
import com.yatraflow.admin.hotel.repository.projection.HotelAmenitySummary;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface HotelRepository extends JpaRepository<Hotel, Long> , JpaSpecificationExecutor<Hotel> {

    Optional<Hotel> findBySlug(String slug);

    boolean existsByHotelCode(String hotelCode);

    boolean existsBySlug(String slug);

    boolean existsByNameIgnoreCaseAndLocationId(String name, Long locationId);

    boolean existsByNameIgnoreCaseAndLocationIdAndIdNot(
            String name,
            Long locationId,
            Long hotelId
    );

    @Override
    @EntityGraph(attributePaths = {"location"})
    Page<Hotel> findAll(
            Specification<Hotel> spec,
            Pageable pageable
    );

    @Query("""
        SELECT
            h.id AS hotelId,
            amenity AS amenity
        FROM Hotel h
        JOIN h.amenities amenity
        WHERE h.id IN :hotelIds
        """)
    List<HotelAmenitySummary> findAmenitiesByHotelIds(
            @Param("hotelIds") List<Long> hotelIds
    );

    @Query("""
        SELECT h
        FROM Hotel h
        JOIN FETCH h.location l
        WHERE h.id = :hotelId
          AND h.active = true
          AND h.status = :status
          AND l.active = true
        """)
    Optional<Hotel> findActiveCustomerHotelById(
            @Param("hotelId") Long hotelId,
            @Param("status")HotelStatus status
            );



    @EntityGraph(attributePaths = {
            "location",
            "images",
            "amenities"
    })
    @Query("""
        SELECT h
        FROM Hotel h
        WHERE h.id = :hotelId
        """)
    Optional<Hotel> findByIdForSearchIndex(
            @Param("hotelId") Long hotelId
    );


    @Query("""
        SELECT h.id
        FROM Hotel h
        ORDER BY h.id ASC
        """)
    Slice<Long> findHotelIdsForReindexing(Pageable pageable);

    @EntityGraph(attributePaths = {"location", "images"})
    List<Hotel> findAllByIdIn(List<Long> ids);

    @Query("""
    SELECT h.id
    FROM Hotel h
    WHERE h.location.id = :locationId
    """)
    List<Long> findHotelIdsByLocationId(
            @Param("locationId") Long locationId
    );
}
