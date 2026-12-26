
package com.yatraflow.customer.hotel.dto.response;

import com.yatraflow.pricing.dto.PriceBreakdownItem;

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
        Integer rooms,

        BigDecimal roomBasePrice,
        BigDecimal extraAdultPrice,
        BigDecimal extraChildCharges,

        BigDecimal grossAmount,
        BigDecimal discountAmount,
        BigDecimal taxableAmount,
        BigDecimal taxAmount,
        BigDecimal platformFeeAmount,
        BigDecimal totalAmount,

        List<NightlyPriceBreakdown> nightlyBreakdown,
        List<PriceBreakdownItem> pricingBreakdown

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
