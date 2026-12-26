package com.yatraflow.customer.hotel.booking.service;

import com.yatraflow.admin.hotel.entity.HotelRoomInventory;
import com.yatraflow.admin.hotel.repository.HotelRoomInventoryRepository;
import com.yatraflow.exception.BusinessException;
import com.yatraflow.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class HotelInventoryReservationServiceImpl implements HotelInventoryReservationService {

    private final HotelRoomInventoryRepository inventoryRepository;

    /*
     * Reserve inventory for every night of the requested stay.
     *
     * This method must execute inside the parent booking transaction.
     */

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void reserveRooms(Long roomTypeId, LocalDate checkInDate, LocalDate checkOutDate, Integer requestedRooms) {

        validateRequest(roomTypeId,checkInDate,checkOutDate,requestedRooms);

        List<HotelRoomInventory> inventories = lockInventory(roomTypeId,checkInDate,checkOutDate);



        validateInventoryCoverage(
                inventories,
                checkInDate,
                checkOutDate
        );

        // Validate every night before modifying any inventory row.

        // Validate every night before modifying any inventory row.
        for (HotelRoomInventory inventory : inventories) {

            validateInventoryCounters(inventory);

            if (inventory.getAvailableRooms() < requestedRooms) {

                log.warn(
                        "Hotel inventory unavailable. roomTypeId={}, date={}, requestedRooms={}, availableRooms={}",
                        roomTypeId,
                        inventory.getInventoryDate(),
                        requestedRooms,
                        inventory.getAvailableRooms()
                );

                throw new BusinessException(
                        "Insufficient rooms available for date: "
                                + inventory.getInventoryDate()
                );
            }
        }

        // All nights are available. Reserve every night.
        for (HotelRoomInventory inventory : inventories) {

            inventory.setReservedRooms(
                    inventory.getReservedRooms() + requestedRooms
            );
        }

        // Managed entities are automatically updated by JPA dirty checking.
        log.info(
                "Hotel inventory reserved. roomTypeId={}, checkIn={}, checkOut={}, rooms={}",
                roomTypeId,
                checkInDate,
                checkOutDate,
                requestedRooms
        );
    }


    /*
     * Release inventory when a pending booking is cancelled or expires.
     */
    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void releaseReservedRooms(Long roomTypeId, LocalDate checkInDate, LocalDate checkOutDate, Integer roomsToRelease) {

        validateRequest(roomTypeId,checkInDate,checkOutDate,roomsToRelease);

        List<HotelRoomInventory> inventories = lockInventory(roomTypeId,checkInDate,checkOutDate);

        validateInventoryCoverage(inventories,checkInDate,checkOutDate);

        // Validate all rows before changing any row.

        for (HotelRoomInventory inventory : inventories) {

            validateInventoryCounters(inventory);

            if (inventory.getReservedRooms() < roomsToRelease) {

                log.error(
                        "Inventory reservation inconsistency. roomTypeId={}, date={}, reservedRooms={}, releaseRequested={}",
                        roomTypeId,
                        inventory.getInventoryDate(),
                        inventory.getReservedRooms(),
                        roomsToRelease
                );

                throw new BusinessException(
                        "Unable to release inventory because the reservation "
                                + "is inconsistent."
                );


            }

            if (!checkOutDate.isAfter(checkInDate)) {
                throw new BusinessException(
                        "Check-out date must be after check-in date."
                );
            }
        }

        for (HotelRoomInventory inventory : inventories) {

            inventory.setReservedRooms(
                    inventory.getReservedRooms() - roomsToRelease
            );
        }

        log.info(
                "Hotel inventory reservation released. roomTypeId={}, checkIn={}, checkOut={}, rooms={}",
                roomTypeId,
                checkInDate,
                checkOutDate,
                roomsToRelease
        );
    }

    /*
     * Convert reserved inventory into confirmed booked inventory.
     * Call only after verified payment success.
     */
    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void confirmReservedRooms(Long roomTypeId, LocalDate checkInDate, LocalDate checkOutDate, Integer roomsToConfirm) {

        validateRequest(roomTypeId,checkInDate,checkOutDate,roomsToConfirm);

        List<HotelRoomInventory> inventories = lockInventory(roomTypeId,checkInDate,checkOutDate);

        validateInventoryCoverage(inventories,checkInDate,checkOutDate);

        // Validate all rows before changing any row.

        for (HotelRoomInventory inventory : inventories) {

            validateInventoryCounters(inventory);

            if (inventory.getReservedRooms() < roomsToConfirm) {

                log.error(
                        "Unable to confirm inventory. roomTypeId={}, date={}, reservedRooms={}, requestedRooms={}",
                        roomTypeId,
                        inventory.getInventoryDate(),
                        inventory.getReservedRooms(),
                        roomsToConfirm
                );

                throw new BusinessException(
                        "Reserved inventory is insufficient for confirmation."
                );
            }
        }

        for (HotelRoomInventory inventory : inventories) {

            inventory.setReservedRooms(
                    inventory.getReservedRooms() - roomsToConfirm
            );

            inventory.setBookedRooms(
                    inventory.getBookedRooms() + roomsToConfirm
            );
        }

        log.info(
                "Hotel inventory confirmed. roomTypeId={}, checkIn={}, checkOut={}, rooms={}",
                roomTypeId,
                checkInDate,
                checkOutDate,
                roomsToConfirm
        );
    }

    // =========================================================
    // INTERNAL HELPERS
    // =========================================================

    private List<HotelRoomInventory> lockInventory(
            Long roomTypeId,
            LocalDate checkInDate,
            LocalDate checkOutDate
    ) {

        return inventoryRepository.findInventoryForBookingWithLock(
                roomTypeId,
                checkInDate,
                checkOutDate
        );
    }

    private void validateInventoryCoverage(
            List<HotelRoomInventory> inventories,
            LocalDate checkInDate,
            LocalDate checkOutDate
    ) {

        long expectedNights = ChronoUnit.DAYS.between(
                checkInDate,
                checkOutDate
        );

        if (inventories.size() != expectedNights) {

            log.warn(
                    "Incomplete hotel inventory configuration. roomTypeId={}, expectedNights={}, availableInventoryRows={}",
                    inventories.isEmpty()
                            ? null
                            : inventories.getFirst().getRoomType().getId(),
                    expectedNights,
                    inventories.size()
            );

            throw new ResourceNotFoundException(
                    "Inventory is not configured for all selected dates."
            );
        }

        // Verify continuous dates, not just row count.
        LocalDate expectedDate = checkInDate;

        for (HotelRoomInventory inventory : inventories) {

            if (!expectedDate.equals(inventory.getInventoryDate())) {

                throw new ResourceNotFoundException(
                        "Inventory is missing for date: " + expectedDate
                );
            }

            expectedDate = expectedDate.plusDays(1);
        }
    }


    private void validateInventoryCounters(
            HotelRoomInventory inventory
    ) {

        if (inventory.getTotalRooms() == null
                || inventory.getBookedRooms() == null
                || inventory.getReservedRooms() == null
                || inventory.getBlockedRooms() == null
                || inventory.getTotalRooms() < 0
                || inventory.getBookedRooms() < 0
                || inventory.getReservedRooms() < 0
                || inventory.getBlockedRooms() < 0) {

            log.error(
                    "Invalid hotel inventory counters. inventoryId={}, inventoryDate={}",
                    inventory.getId(),
                    inventory.getInventoryDate()
            );

            throw new BusinessException(
                    "Invalid hotel inventory configuration."
            );
        }

        long occupiedRooms =
                (long) inventory.getBookedRooms()
                        + inventory.getReservedRooms()
                        + inventory.getBlockedRooms();

        if (occupiedRooms > inventory.getTotalRooms()) {

            log.error(
                    "Hotel inventory capacity exceeded. inventoryId={}, totalRooms={}, occupiedRooms={}",
                    inventory.getId(),
                    inventory.getTotalRooms(),
                    occupiedRooms
            );

            throw new BusinessException(
                    "Hotel inventory configuration is inconsistent."
            );
        }
    }

    private void validateRequest(Long roomTypeId, LocalDate checkInDate,
                                 LocalDate checkOutDate, Integer rooms)
    {
        if(roomTypeId == null || roomTypeId <= 0) {
            throw new BusinessException("Invalid room type ID.");
        }

        if(checkInDate == null || checkOutDate == null){
            throw new BusinessException("Invalid booking date range");
        }

        if (rooms == null || rooms <= 0) {
            throw new BusinessException("Requested room count must be positive.");
        }

        long nights = ChronoUnit.DAYS.between(checkInDate, checkOutDate);

        if (nights > 30) {
            throw new BusinessException(
                    "Maximum booking duration is 30 nights."
            );
        }

    }
}
