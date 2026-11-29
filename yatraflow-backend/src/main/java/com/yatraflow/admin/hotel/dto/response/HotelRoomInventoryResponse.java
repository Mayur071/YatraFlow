package com.yatraflow.admin.hotel.dto.response;

import java.math.BigDecimal;
import java.time.LocalDate;

public record HotelRoomInventoryResponse(

        Long id,
        Long hotelId,
        Long roomTypeId,
        LocalDate inventoryDate,
        Integer totalRooms,
        Integer bookedRooms,
        Integer reservedRooms,
        Integer blockedRooms,
        Integer availableRooms,
        BigDecimal pricePerNight,
        Long version
) {
}
