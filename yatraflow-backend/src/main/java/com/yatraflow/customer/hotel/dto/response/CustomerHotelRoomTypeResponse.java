package com.yatraflow.customer.hotel.dto.response;

import com.yatraflow.admin.hotel.enums.RoomTypeCategory;

public record CustomerHotelRoomTypeResponse(

        Long roomTypeId,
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

        // Included benefits
        Boolean breakfastIncluded,
        Boolean refundable

) {
}