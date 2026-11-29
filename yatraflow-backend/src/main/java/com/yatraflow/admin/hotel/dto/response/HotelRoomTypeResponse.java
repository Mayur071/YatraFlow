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
        Integer maxOccupancy,
        Integer bedCount,
        String bedDescription,
        Integer totalRooms,
        BigDecimal basePricePerNight,
        Boolean breakfastIncluded,
        Boolean refundable,
        Boolean active
) {
}
