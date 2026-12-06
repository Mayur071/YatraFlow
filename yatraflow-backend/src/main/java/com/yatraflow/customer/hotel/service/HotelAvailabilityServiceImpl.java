
package com.yatraflow.customer.hotel.service;

import com.yatraflow.admin.hotel.entity.Hotel;
import com.yatraflow.admin.hotel.entity.HotelRoomInventory;
import com.yatraflow.admin.hotel.entity.HotelRoomType;
import com.yatraflow.admin.hotel.enums.HotelStatus;
import com.yatraflow.admin.hotel.repository.HotelRepository;
import com.yatraflow.admin.hotel.repository.HotelRoomInventoryRepository;
import com.yatraflow.admin.hotel.repository.HotelRoomTypeRepository;
import com.yatraflow.customer.hotel.dto.request.HotelAvailabilityRequest;
import com.yatraflow.customer.hotel.dto.response.HotelAvailabilityResponse;
import com.yatraflow.exception.BusinessException;
import com.yatraflow.exception.ResourceNotFoundException;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class HotelAvailabilityServiceImpl implements HotelAvailabilityService {

    private static final int MAX_STAY_NIGHTS = 30;

    private final HotelRepository hotelRepository;
    private final HotelRoomTypeRepository roomTypeRepository;
    private final HotelRoomInventoryRepository inventoryRepository;

    @Override
    public HotelAvailabilityResponse checkAvailability(
            Long hotelId,
            Long roomTypeId,
            HotelAvailabilityRequest request
    ) {
        validateRequest(hotelId, roomTypeId, request);

        log.info(
                "Checking hotel availability. hotelId={}, roomTypeId={}, checkIn={}, checkOut={}",
                hotelId,
                roomTypeId,
                request.getCheckInDate(),
                request.getCheckOutDate()
        );

        Hotel hotel = getBookableHotel(hotelId);

        HotelRoomType roomType = getActiveRoomType(roomTypeId, hotelId);

        validateRoomConfiguration(roomType);
        validateGuestOccupancy(roomType, request);

        long totalNights = ChronoUnit.DAYS.between(
                request.getCheckInDate(),
                request.getCheckOutDate()
        );

        Map<LocalDate, HotelRoomInventory> inventoryByDate =
                getRequiredInventory(
                        roomTypeId,
                        request.getCheckInDate(),
                        request.getCheckOutDate(),
                        totalNights
                );

        return buildAvailabilityResponse(
                hotel,
                roomType,
                request,
                totalNights,
                inventoryByDate
        );
    }

    // ---------------------------------------------------------
    // REQUEST VALIDATION
    // ---------------------------------------------------------

    private void validateRequest(
            Long hotelId,
            Long roomTypeId,
            HotelAvailabilityRequest request
    ) {
        if (hotelId == null || hotelId <= 0
                || roomTypeId == null || roomTypeId <= 0) {
            throw new BusinessException(
                    "Valid hotel ID and room type ID are required."
            );
        }

        if (request == null) {
            throw new BusinessException(
                    "Availability request is required."
            );
        }

        LocalDate checkIn = request.getCheckInDate();
        LocalDate checkOut = request.getCheckOutDate();

        if (checkIn == null || checkOut == null) {
            throw new BusinessException(
                    "Check-in and check-out dates are required."
            );
        }

        if (checkIn.isBefore(LocalDate.now())) {
            throw new BusinessException(
                    "Check-in date must be today or in the future."
            );
        }

        if (!checkOut.isAfter(checkIn)) {
            throw new BusinessException(
                    "Check-out date must be after check-in date."
            );
        }

        long nights = ChronoUnit.DAYS.between(checkIn, checkOut);

        if (nights > MAX_STAY_NIGHTS) {
            throw new BusinessException(
                    "Stay duration cannot exceed "
                            + MAX_STAY_NIGHTS + " nights."
            );
        }

        if (request.getAdults() == null || request.getAdults() < 1) {
            throw new BusinessException(
                    "At least one adult is required."
            );
        }

        if (request.getChildren() == null || request.getChildren() < 0) {
            throw new BusinessException(
                    "Children count cannot be negative."
            );
        }

        if (request.getRooms() == null || request.getRooms() < 1) {
            throw new BusinessException(
                    "At least one room is required."
            );
        }
    }

    // ---------------------------------------------------------
    // HOTEL VALIDATION
    // ---------------------------------------------------------

    private Hotel getBookableHotel(Long hotelId) {

        Hotel hotel = hotelRepository.findById(hotelId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Hotel not found with ID: " + hotelId
                ));

        if (!Boolean.TRUE.equals(hotel.getActive())
                || hotel.getStatus() != HotelStatus.ACTIVE) {
            throw new BusinessException(
                    "This hotel is currently unavailable for booking."
            );
        }

        return hotel;
    }

    // ---------------------------------------------------------
    // ROOM TYPE VALIDATION
    // ---------------------------------------------------------

    private HotelRoomType getActiveRoomType(
            Long roomTypeId,
            Long hotelId
    ) {
        HotelRoomType roomType = roomTypeRepository
                .findByIdAndHotelId(roomTypeId, hotelId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Room type not found for the specified hotel."
                ));

        if (!Boolean.TRUE.equals(roomType.getActive())) {
            throw new BusinessException(
                    "This room type is currently inactive."
            );
        }

        return roomType;
    }

    private void validateRoomConfiguration(HotelRoomType roomType) {

        Integer maxOccupancy = roomType.getMaxOccupancy();
        Integer maxAdults = roomType.getMaxAdults();
        Integer maxChildren = roomType.getMaxChildren();
        Integer includedAdults = roomType.getIncludedAdults();
        Integer includedChildren = roomType.getIncludedChildren();

        if (maxOccupancy == null || maxOccupancy < 1
                || maxAdults == null || maxAdults < 1
                || maxChildren == null || maxChildren < 0
                || includedAdults == null || includedAdults < 0
                || includedChildren == null || includedChildren < 0) {

            throw new BusinessException(
                    "Room occupancy configuration is invalid."
            );
        }

        if (includedAdults > maxAdults
                || includedChildren > maxChildren
                || (long) includedAdults + includedChildren > maxOccupancy) {

            throw new BusinessException(
                    "Room included occupancy configuration is invalid."
            );
        }
    }

    // ---------------------------------------------------------
    // GUEST OCCUPANCY VALIDATION
    // ---------------------------------------------------------

    private void validateGuestOccupancy(
            HotelRoomType roomType,
            HotelAvailabilityRequest request
    ) {
        long rooms = request.getRooms();

        long maximumAdults = (long) roomType.getMaxAdults() * rooms;
        long maximumChildren = (long) roomType.getMaxChildren() * rooms;
        long maximumOccupancy = (long) roomType.getMaxOccupancy() * rooms;

        long requestedGuests =
                (long) request.getAdults() + request.getChildren();

        if (request.getAdults() > maximumAdults) {
            throw new BusinessException(
                    "Adult count exceeds the selected rooms' capacity."
            );
        }

        if (request.getChildren() > maximumChildren) {
            throw new BusinessException(
                    "Children count exceeds the selected rooms' capacity."
            );
        }

        if (requestedGuests > maximumOccupancy) {
            throw new BusinessException(
                    "Total guests exceed the selected rooms' capacity."
            );
        }
    }

    // ---------------------------------------------------------
    // INVENTORY RETRIEVAL AND VALIDATION
    // ---------------------------------------------------------

    private Map<LocalDate, HotelRoomInventory> getRequiredInventory(
            Long roomTypeId,
            LocalDate checkInDate,
            LocalDate checkOutDate,
            long expectedNights
    ) {
        List<HotelRoomInventory> inventories =
                inventoryRepository
                        .findByRoomTypeIdAndInventoryDateBetweenOrderByInventoryDateAsc(
                                roomTypeId,
                                checkInDate,
                                checkOutDate.minusDays(1)
                        );

        Map<LocalDate, HotelRoomInventory> inventoryByDate =
                new HashMap<>();

        for (HotelRoomInventory inventory : inventories) {

            LocalDate inventoryDate = inventory.getInventoryDate();

            if (inventoryDate == null) {
                throw new BusinessException(
                        "Invalid inventory date configuration."
                );
            }

            validateInventory(inventory);

            HotelRoomInventory previousInventory =
                    inventoryByDate.put(inventoryDate, inventory);

            if (previousInventory != null) {
                throw new BusinessException(
                        "Duplicate inventory configuration for date: "
                                + inventoryDate
                );
            }
        }

        if (inventoryByDate.size() != expectedNights) {
            throw new BusinessException(
                    "Inventory is not configured for all selected dates."
            );
        }

        LocalDate currentDate = checkInDate;

        while (currentDate.isBefore(checkOutDate)) {

            if (!inventoryByDate.containsKey(currentDate)) {
                throw new BusinessException(
                        "Inventory is not configured for date: "
                                + currentDate
                );
            }

            currentDate = currentDate.plusDays(1);
        }

        return inventoryByDate;
    }

    private void validateInventory(HotelRoomInventory inventory) {

        Integer totalRooms = inventory.getTotalRooms();
        Integer bookedRooms = inventory.getBookedRooms();
        Integer reservedRooms = inventory.getReservedRooms();
        Integer blockedRooms = inventory.getBlockedRooms();

        if (totalRooms == null || totalRooms < 0
                || bookedRooms == null || bookedRooms < 0
                || reservedRooms == null || reservedRooms < 0
                || blockedRooms == null || blockedRooms < 0) {

            throw new BusinessException(
                    "Invalid room inventory configuration for date: "
                            + inventory.getInventoryDate()
            );
        }

        long occupiedRooms =
                (long) bookedRooms + reservedRooms + blockedRooms;

        if (occupiedRooms > totalRooms) {
            throw new BusinessException(
                    "Inventory configuration is inconsistent for date: "
                            + inventory.getInventoryDate()
            );
        }
    }

    // ---------------------------------------------------------
    // AVAILABILITY RESPONSE
    // ---------------------------------------------------------

    private HotelAvailabilityResponse buildAvailabilityResponse(
            Hotel hotel,
            HotelRoomType roomType,
            HotelAvailabilityRequest request,
            long totalNights,
            Map<LocalDate, HotelRoomInventory> inventoryByDate
    ) {
        List<HotelAvailabilityResponse.NightlyAvailability>
                nightlyAvailability = new ArrayList<>();

        int minimumAvailableRooms = Integer.MAX_VALUE;
        boolean availableForEntireStay = true;

        LocalDate currentDate = request.getCheckInDate();

        while (currentDate.isBefore(request.getCheckOutDate())) {

            HotelRoomInventory inventory =
                    inventoryByDate.get(currentDate);

            int availableRooms = inventory.getAvailableRooms();

            boolean available =
                    availableRooms >= request.getRooms();

            if (!available) {
                availableForEntireStay = false;
            }

            minimumAvailableRooms = Math.min(
                    minimumAvailableRooms,
                    availableRooms
            );

            nightlyAvailability.add(
                    new HotelAvailabilityResponse.NightlyAvailability(
                            currentDate,
                            availableRooms,
                            available
                    )
            );

            currentDate = currentDate.plusDays(1);
        }

        return new HotelAvailabilityResponse(
                hotel.getId(),
                roomType.getId(),
                request.getCheckInDate(),
                request.getCheckOutDate(),
                Math.toIntExact(totalNights),
                request.getAdults(),
                request.getChildren(),
                request.getRooms(),
                minimumAvailableRooms,
                availableForEntireStay,
                nightlyAvailability
        );
    }
}
