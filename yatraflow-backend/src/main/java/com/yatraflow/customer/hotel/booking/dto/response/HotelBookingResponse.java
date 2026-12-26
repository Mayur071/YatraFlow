
package com.yatraflow.customer.hotel.booking.dto.response;

import com.yatraflow.customer.hotel.booking.enums.BookingStatus;
import com.yatraflow.customer.hotel.booking.enums.PaymentStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

public record HotelBookingResponse(

        Long id,

        String bookingReference,

        HotelSummary hotel,

        RoomTypeSummary roomType,

        LocalDate checkInDate,

        LocalDate checkOutDate,

        Integer totalNights,

        Integer adults,

        Integer children,

        Integer rooms,

        PricingSummary pricing,

        BookingStatus bookingStatus,

        PaymentStatus paymentStatus,

        Instant holdExpiresAt,

        Instant confirmedAt,

        Instant createdAt

) {

    public record HotelSummary(
            Long id,
            String name,
            String slug
    ) {}

    public record RoomTypeSummary(
            Long id,
            String name
    ) {}

    public record PricingSummary(

            String currency,

            BigDecimal roomBasePrice,

            BigDecimal extraAdultPrice,

            BigDecimal extraChildCharges,

            BigDecimal grossAmount,

            BigDecimal discountAmount,

            BigDecimal taxableAmount,

            BigDecimal taxAmount,

            BigDecimal platformFeeAmount,

            BigDecimal totalAmount,

            String couponCode

    ) {}
}
