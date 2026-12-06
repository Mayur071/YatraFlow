
package com.yatraflow.customer.hotel.dto.response;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record HotelPriceCalculationResponse(

        Long hotelId,
        Long roomTypeId,
        LocalDate checkInDate,
        LocalDate checkOut,
        Integer totalNights,
        Integer adults,
        Integer children,
        BigDecimal roomBasePrice,
        BigDecimal extraAdultPrice,
        BigDecimal extraChildCharges,
        BigDecimal totalAmount,
        List<NightlyPriceBreakdown> nightlyBreakdown

) {

    public record NightlyPriceBreakdown(
            LocalDate date,
            BigDecimal basePrice,
            BigDecimal extraAdultCharges,
            BigDecimal extraChildCharges,
            BigDecimal totalPrice
    ) {
    }
}
