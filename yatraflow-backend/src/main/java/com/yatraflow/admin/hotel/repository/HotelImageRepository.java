package com.yatraflow.admin.hotel.repository;

import com.yatraflow.admin.hotel.entity.HotelImage;
import com.yatraflow.admin.hotel.repository.projection.HotelImageSummary;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface HotelImageRepository extends JpaRepository<HotelImage, Long> {

    // Fetch all images belonging to a hotel
    List<HotelImage> findByHotelIdOrderByDisplayOrderAsc(Long hotelId);

    // Verify that an image belongs to the given hotel
    Optional<HotelImage> findByIdAndHotelId(Long imageId, Long hotelId);

    // Count images belonging to a hotel
    long countByHotelId(Long hotelId);

    // Check whether a hotel already has a featured image
    boolean existsByHotelIdAndFeaturedTrue(Long hotelId);

    // Retrieve the featured image of a hotel
    Optional<HotelImage> findByHotelIdAndFeaturedTrue(Long hotelId);

    @Modifying
    @Query("UPDATE HotelImage hi SET hi.featured = CASE WHEN hi.id = :imageId THEN true ELSE false END WHERE hi.hotel.id = :hotelId")
    int updateFeaturedImage(@Param("hotelId") Long hotelId, @Param("imageId") Long imageId);

    List<HotelImage> findByHotelIdInOrderByDisplayOrderAsc(
            List<Long> hotelIds
    );

    @Query("""
        SELECT
            hi.hotel.id AS hotelId,
            hi.imageUrl AS imageUrl,
            hi.featured AS featured,
            hi.displayOrder AS displayOrder
        FROM HotelImage hi
        WHERE hi.hotel.id IN :hotelIds
        ORDER BY hi.hotel.id, hi.displayOrder
        """)
    List<HotelImageSummary> findImageSummariesByHotelIds(
            @Param("hotelIds") List<Long> hotelIds
    );
}
