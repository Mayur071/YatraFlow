package com.yatraflow.admin.hotel.repository;

import com.yatraflow.admin.hotel.entity.HotelRoomInventory;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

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


    /**
     * Locks all inventory rows for the requested stay.
     *
     * Check-in is inclusive and check-out is exclusive.
     * Rows are always locked in ascending date order.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT inventory
        FROM HotelRoomInventory inventory
        WHERE inventory.roomType.id = :roomTypeId
          AND inventory.inventoryDate >= :checkInDate
          AND inventory.inventoryDate < :checkOutDate
        ORDER BY inventory.inventoryDate ASC
        """)
    List<HotelRoomInventory> findInventoryForBookingWithLock(
            @Param("roomTypeId") Long roomTypeId,
            @Param("checkInDate") LocalDate checkInDate,
            @Param("checkOutDate") LocalDate checkOutDate
    );
}
