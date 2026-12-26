
package com.yatraflow.customer.hotel.service;

import com.yatraflow.admin.hotel.entity.Hotel;
import com.yatraflow.admin.hotel.entity.HotelRoomInventory;
import com.yatraflow.admin.hotel.entity.HotelRoomType;
import com.yatraflow.admin.hotel.enums.HotelStatus;
import com.yatraflow.admin.hotel.repository.HotelRepository;
import com.yatraflow.admin.hotel.repository.HotelRoomInventoryRepository;
import com.yatraflow.admin.hotel.repository.HotelRoomTypeRepository;

import com.yatraflow.customer.hotel.dto.request.HotelPriceCalculationRequest;
import com.yatraflow.customer.hotel.dto.response.HotelPriceCalculationResponse;

import com.yatraflow.exception.BusinessException;
import com.yatraflow.exception.ResourceNotFoundException;

import com.yatraflow.pricing.dto.PricingCalculationRequest;
import com.yatraflow.pricing.dto.PricingCalculationResult;
import com.yatraflow.pricing.engine.PricingEngine;
import com.yatraflow.pricing.enums.PricingModule;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Currency;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class HotelPricingServiceImpl implements HotelPricingService {

    private static final int MONEY_SCALE = 2;
    private static final RoundingMode ROUNDING_MODE = RoundingMode.HALF_UP;
    private static final int MAX_STAY_NIGHTS = 30;

    private final HotelRepository hotelRepository;
    private final HotelRoomTypeRepository roomTypeRepository;
    private final HotelRoomInventoryRepository inventoryRepository;
    private final PricingEngine pricingEngine;

    @Override
    public HotelPriceCalculationResponse calculatePrice(
            Long hotelId,
            Long roomTypeId,
            HotelPriceCalculationRequest request
    ) {

        validateRequest(hotelId, roomTypeId, request);

        log.info(
                "Calculating hotel price: hotelId={}, roomTypeId={}, checkIn={}, checkOut={}",
                hotelId,
                roomTypeId,
                request.getCheckInDate(),
                request.getCheckOutDate()
        );

        Hotel hotel = getBookableHotel(hotelId);

        HotelRoomType roomType = getActiveRoomType(
                roomTypeId,
                hotelId
        );

        validateRoomConfiguration(roomType);
        validateGuestOccupancy(roomType, request);

        long nights = calculateNights(
                request.getCheckInDate(),
                request.getCheckOutDate()
        );

        Map<LocalDate, HotelRoomInventory> inventoryByDate =
                getRequiredInventory(
                        roomTypeId,
                        request.getCheckInDate(),
                        request.getCheckOutDate(),
                        nights,
                        request.getRooms()
                );

        return buildPriceResponse(
                hotel,
                roomType,
                request,
                nights,
                inventoryByDate
        );
    }

    // =========================================================
    // REQUEST VALIDATION
    // =========================================================

    private void validateRequest(
            Long hotelId,
            Long roomTypeId,
            HotelPriceCalculationRequest request
    ) {

        if (hotelId == null || hotelId <= 0
                || roomTypeId == null || roomTypeId <= 0) {

            throw new BusinessException(
                    "Valid hotel ID and room type ID are required."
            );
        }

        if (request == null) {
            throw new BusinessException(
                    "Price calculation request is required."
            );
        }

        if (request.getRooms() == null || request.getRooms() < 1) {
            throw new BusinessException(
                    "At least one room is required."
            );
        }

        LocalDate checkIn = request.getCheckInDate();
        LocalDate checkOut = request.getCheckOutDate();

        if (checkIn == null || checkOut == null) {
            throw new BusinessException(
                    "Check-in and check-out dates are required."
            );
        }

        if (!checkIn.isAfter(LocalDate.now())) {
            throw new BusinessException(
                    "Check-in date must be in the future."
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
    }

    // =========================================================
    // HOTEL VALIDATION
    // =========================================================

    private Hotel getBookableHotel(Long hotelId) {

        Hotel hotel = hotelRepository
                .findActiveCustomerHotelById(hotelId, HotelStatus.ACTIVE)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Active hotel not found with ID: " + hotelId
                        )
                );

        if (!Boolean.TRUE.equals(hotel.getActive())
                || hotel.getStatus() != HotelStatus.ACTIVE) {

            throw new BusinessException(
                    "This hotel is not currently available for booking."
            );
        }

        return hotel;
    }

    // =========================================================
    // ROOM TYPE VALIDATION
    // =========================================================

    private HotelRoomType getActiveRoomType(
            Long roomTypeId,
            Long hotelId
    ) {

        HotelRoomType roomType = roomTypeRepository
                .findByIdAndHotelId(roomTypeId, hotelId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Room type not found for the specified hotel."
                        )
                );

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

        validatePriceConfiguration(roomType);
    }

    private void validatePriceConfiguration(HotelRoomType roomType) {

        validateMoney(
                roomType.getBasePricePerNight(),
                "Base room price"
        );

        validateMoney(
                roomType.getExtraAdultPrice(),
                "Extra adult price"
        );

        validateMoney(
                roomType.getExtraChildPrice(),
                "Extra child price"
        );
    }

    private void validateMoney(BigDecimal amount, String fieldName) {

        if (amount == null || amount.signum() < 0) {
            throw new BusinessException(
                    fieldName + " is not configured correctly."
            );
        }
    }

    // =========================================================
    // GUEST OCCUPANCY VALIDATION
    // =========================================================

    private void validateGuestOccupancy(
            HotelRoomType roomType,
            HotelPriceCalculationRequest request
    ) {

        int adults = request.getAdults();
        int children = request.getChildren();
        int rooms = request.getRooms();

        long totalGuests = (long) adults + children;

        long maxAdults = (long) roomType.getMaxAdults() * rooms;
        long maxChildren = (long) roomType.getMaxChildren() * rooms;
        long maxOccupancy = (long) roomType.getMaxOccupancy() * rooms;

        if (adults > maxAdults) {
            throw new BusinessException(
                    "Adult count exceeds the maximum capacity of selected rooms."
            );
        }

        if (children > maxChildren) {
            throw new BusinessException(
                    "Children count exceeds the maximum capacity of selected rooms."
            );
        }

        if (totalGuests > maxOccupancy) {
            throw new BusinessException(
                    "Total guests exceed the maximum occupancy of selected rooms."
            );
        }
    }

    // =========================================================
    // STAY DURATION
    // =========================================================

    private long calculateNights(
            LocalDate checkInDate,
            LocalDate checkOutDate
    ) {

        long nights = ChronoUnit.DAYS.between(
                checkInDate,
                checkOutDate
        );

        if (nights <= 0) {
            throw new BusinessException(
                    "Stay duration must be at least one night."
            );
        }

        return nights;
    }

    // =========================================================
    // INVENTORY VALIDATION
    // =========================================================

    private Map<LocalDate, HotelRoomInventory> getRequiredInventory(
            Long roomTypeId,
            LocalDate checkInDate,
            LocalDate checkOutDate,
            long expectedNights,
            int expectedRooms
    ) {

        LocalDate lastNight = checkOutDate.minusDays(1);

        List<HotelRoomInventory> inventories = inventoryRepository
                .findByRoomTypeIdAndInventoryDateBetweenOrderByInventoryDateAsc(
                        roomTypeId,
                        checkInDate,
                        lastNight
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
                                + inventoryDate
                );
            }

            long occupiedRooms = (long) bookedRooms
                    + reservedRooms
                    + blockedRooms;

            long availableRooms = (long) totalRooms - occupiedRooms;

            if (availableRooms < expectedRooms) {
                throw new BusinessException(
                        "Insufficient rooms available for date: " + inventoryDate
                );
            }

            HotelRoomInventory previous = inventoryByDate.put(
                    inventoryDate,
                    inventory
            );

            if (previous != null) {
                throw new BusinessException(
                        "Duplicate inventory configuration found for date: "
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

            HotelRoomInventory inventory =
                    inventoryByDate.get(currentDate);

            if (inventory == null) {
                throw new BusinessException(
                        "Nightly inventory is not configured for date: "
                                + currentDate
                );
            }

            validateMoney(
                    inventory.getPricePerNight(),
                    "Nightly price for " + currentDate
            );

            currentDate = currentDate.plusDays(1);
        }

        return inventoryByDate;
    }

    // =========================================================
    // PRICE CALCULATION + CENTRAL PRICING ENGINE
    // =========================================================

    private HotelPriceCalculationResponse buildPriceResponse(
            Hotel hotel,
            HotelRoomType roomType,
            HotelPriceCalculationRequest request,
            long nights,
            Map<LocalDate, HotelRoomInventory> inventoryByDate
    ) {

        int rooms = request.getRooms();

        long includedAdults =
                (long) roomType.getIncludedAdults() * rooms;

        long includedChildren =
                (long) roomType.getIncludedChildren() * rooms;

        int extraAdults = Math.toIntExact(
                Math.max(0L, (long) request.getAdults() - includedAdults)
        );

        int extraChildren = Math.toIntExact(
                Math.max(0L, (long) request.getChildren() - includedChildren)
        );

        BigDecimal extraAdultChargePerNight =
                calculateExtraAdultCharge(roomType, extraAdults);

        BigDecimal extraChildChargePerNight =
                calculateExtraChildCharge(roomType, extraChildren);

        BigDecimal totalBasePrice = BigDecimal.ZERO;
        BigDecimal totalExtraAdultCharges = BigDecimal.ZERO;
        BigDecimal totalExtraChildCharges = BigDecimal.ZERO;

        List<HotelPriceCalculationResponse.NightlyPriceBreakdown>
                nightlyBreakdown = new ArrayList<>();

        LocalDate currentDate = request.getCheckInDate();

        while (currentDate.isBefore(request.getCheckOutDate())) {

            HotelRoomInventory inventory =
                    inventoryByDate.get(currentDate);

            BigDecimal basePrice = inventory.getPricePerNight()
                    .multiply(BigDecimal.valueOf(rooms))
                    .setScale(MONEY_SCALE, ROUNDING_MODE);

            BigDecimal nightlyTotal = basePrice
                    .add(extraAdultChargePerNight)
                    .add(extraChildChargePerNight)
                    .setScale(MONEY_SCALE, ROUNDING_MODE);

            totalBasePrice = totalBasePrice.add(basePrice);

            totalExtraAdultCharges =
                    totalExtraAdultCharges.add(extraAdultChargePerNight);

            totalExtraChildCharges =
                    totalExtraChildCharges.add(extraChildChargePerNight);

            nightlyBreakdown.add(
                    new HotelPriceCalculationResponse.NightlyPriceBreakdown(
                            currentDate,
                            basePrice,
                            extraAdultChargePerNight,
                            extraChildChargePerNight,
                            nightlyTotal
                    )
            );

            currentDate = currentDate.plusDays(1);
        }

        // Gross amount before promotions, fees and taxes.
        BigDecimal grossAmount = totalBasePrice
                .add(totalExtraAdultCharges)
                .add(totalExtraChildCharges)
                .setScale(MONEY_SCALE, ROUNDING_MODE);

        // Prepare central pricing request.
        PricingCalculationRequest pricingRequest =
                PricingCalculationRequest.builder()
                        .module(PricingModule.HOTEL)
                        .referenceId(roomType.getId())
                        .parentReferenceId(hotel.getId())
                        .baseAmount(grossAmount)
                        .couponCode(request.getCouponCode())
                        .currency(Currency.getInstance("INR"))
                        .calculationDate(LocalDate.now())
                        .build();

        // Apply global, hotel and room-type pricing rules.
        PricingCalculationResult pricingResult =
                pricingEngine.calculate(pricingRequest);

        log.info(
                "Hotel price calculated: hotelId={}, roomTypeId={}, grossAmount={}, payableAmount={}",
                hotel.getId(),
                roomType.getId(),
                grossAmount,
                pricingResult.payableAmount()
        );

        return new HotelPriceCalculationResponse(

                hotel.getId(),
                roomType.getId(),

                request.getCheckInDate(),
                request.getCheckOutDate(),

                Math.toIntExact(nights),
                request.getAdults(),
                request.getChildren(),
                rooms,

                totalBasePrice.setScale(MONEY_SCALE, ROUNDING_MODE),
                totalExtraAdultCharges.setScale(MONEY_SCALE, ROUNDING_MODE),
                totalExtraChildCharges.setScale(MONEY_SCALE, ROUNDING_MODE),

                grossAmount,
                pricingResult.discountAmount(),
                pricingResult.taxableAmount(),
                pricingResult.taxAmount(),
                pricingResult.feeAmount(),
                pricingResult.payableAmount(),

                List.copyOf(nightlyBreakdown),
                pricingResult.breakdown()
        );
    }

    // =========================================================
    // EXTRA GUEST CHARGES
    // =========================================================

    private BigDecimal calculateExtraAdultCharge(
            HotelRoomType roomType,
            int extraAdults
    ) {

        return roomType.getExtraAdultPrice()
                .multiply(BigDecimal.valueOf(extraAdults))
                .setScale(MONEY_SCALE, ROUNDING_MODE);
    }

    private BigDecimal calculateExtraChildCharge(
            HotelRoomType roomType,
            int extraChildren
    ) {

        return roomType.getExtraChildPrice()
                .multiply(BigDecimal.valueOf(extraChildren))
                .setScale(MONEY_SCALE, ROUNDING_MODE);
    }
}
