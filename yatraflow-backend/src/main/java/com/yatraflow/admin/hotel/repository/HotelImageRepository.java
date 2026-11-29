package com.yatraflow.admin.hotel.repository;

import com.yatraflow.admin.hotel.entity.HotelImage;
import org.springframework.data.jpa.repository.JpaRepository;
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
}
