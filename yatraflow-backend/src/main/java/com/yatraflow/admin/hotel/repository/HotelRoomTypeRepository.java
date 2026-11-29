package com.yatraflow.admin.hotel.repository;

import com.yatraflow.admin.hotel.entity.HotelRoomType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface HotelRoomTypeRepository extends JpaRepository<HotelRoomType, Long> {

    // Retrieve room types of a hotel
    List<HotelRoomType> findByHotelId(Long hotelId);

    // Retrieve active room types of a hotel
    List<HotelRoomType> findByHotelIdAndActiveTrue(Long hotelId);

    // Verify room type belongs to hotel
    Optional<HotelRoomType> findByIdAndHotelId(Long roomTypeId, Long hotelId);

    // Check duplicate room type code
    boolean existsByRoomTypeCode(String roomTypeCode);

    // Check duplicate room type name within hotel
    boolean existsByHotelIdAndNameIgnoreCase(Long hotelId, String name);

    // Count room types belonging to hotel
    long countByHotelId(Long hotelId);

    Optional<HotelRoomType> findByHotelIdAndNameIgnoreCase(
            Long hotelId,
            String name
    );

    boolean existsByHotelId(Long hotelId);
}
