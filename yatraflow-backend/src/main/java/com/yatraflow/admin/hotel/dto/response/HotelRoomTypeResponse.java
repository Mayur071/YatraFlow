package com.yatraflow.admin.hotel.dto.response;

import com.yatraflow.admin.hotel.enums.RoomTypeCategory;

import java.math.BigDecimal;

public record HotelRoomTypeResponse(
        Long id,
        Long hotelId,
        String roomTypeCode,
        String name,
        String description,
        RoomTypeCategory category,

        // Occupancy
        Integer maxOccupancy,
        Integer maxAdults,
        Integer maxChildren,
        Integer includedAdults,
        Integer includedChildren,

        // Bed configuration
        Integer bedCount,
        String bedDescription,

        // Inventory
        Integer totalRooms,

        // Pricing
        BigDecimal basePricePerNight,
        BigDecimal extraAdultPrice,
        BigDecimal extraChildPrice,

        Boolean breakfastIncluded,
        Boolean refundable,
        Boolean active
) {
}