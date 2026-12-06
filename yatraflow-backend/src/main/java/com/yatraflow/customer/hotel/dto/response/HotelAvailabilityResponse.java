
package com.yatraflow.customer.hotel.dto.response;

import java.time.LocalDate;
import java.util.List;

public record HotelAvailabilityResponse(

        Long hotelId,

        Long roomTypeId,

        LocalDate checkInDate,

        LocalDate checkOutDate,

        Integer totalNights,

        Integer adults,

        Integer children,

        Integer requestedRooms,

        Integer minimumAvailableRooms,

        boolean available,

        List<NightlyAvailability> nightlyAvailability

) {

    public record NightlyAvailability(

            LocalDate date,

            Integer availableRooms,

            boolean available

    ) {
    }
}
