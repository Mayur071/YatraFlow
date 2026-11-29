package com.yatraflow.admin.hotel.repository;

import com.yatraflow.admin.hotel.entity.HotelRoomInventory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface HotelRoomInventoryRepository extends JpaRepository<HotelRoomInventory, Long> {

    // Retrieve inventory of a room type
    List<HotelRoomInventory> findByRoomTypeIdOrderByInventoryDateAsc(Long roomTypeId);

    // Retrieve inventory within a date range
    List<HotelRoomInventory> findByRoomTypeIdAndInventoryDateBetweenOrderByInventoryDateAsc(
            Long roomTypeId,
            LocalDate startDate,
            LocalDate endDate
    );

    // Find inventory for a specific room type and date
    Optional<HotelRoomInventory> findByRoomTypeIdAndInventoryDate(
            Long roomTypeId,
            LocalDate inventoryDate
    );

    // Verify inventory belongs to a room type
    Optional<HotelRoomInventory> findByIdAndRoomTypeId(
            Long inventoryId,
            Long roomTypeId
    );

    // Check if inventory already exists for a date
    boolean existsByRoomTypeIdAndInventoryDate(
            Long roomTypeId,
            LocalDate inventoryDate
    );

    // Count inventory records for a room type
    long countByRoomTypeId(Long roomTypeId);

    boolean existsByRoomTypeId(Long roomTypeId);
}
