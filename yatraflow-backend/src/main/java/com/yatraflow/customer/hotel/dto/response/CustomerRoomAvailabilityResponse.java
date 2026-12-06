package com.yatraflow.customer.hotel.dto.response;

import java.time.LocalDate;
import java.util.List;

public record CustomerRoomAvailabilityResponse(

        Long hotelId,
        Long roomTypeId,

        LocalDate checkInDate,
        LocalDate checkOutDate,

        Integer roomsRequired,

        Boolean available,

        Integer minimumAvailableRooms,

        List<DailyAvailability> dailyAvailability

) {

    public record DailyAvailability(

            LocalDate date,

            Integer availableRooms,

            Boolean available

    ) {
    }
}