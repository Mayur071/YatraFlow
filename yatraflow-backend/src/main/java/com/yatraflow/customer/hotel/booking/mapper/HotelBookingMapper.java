
package com.yatraflow.customer.hotel.booking.mapper;

import com.yatraflow.admin.hotel.entity.HotelRoomType;
import com.yatraflow.customer.hotel.booking.dto.response.HotelBookingResponse;
import com.yatraflow.customer.hotel.booking.entity.HotelBooking;

import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface HotelBookingMapper {

    default HotelBookingResponse toResponse(HotelBooking booking) {

        if (booking == null) {
            return null;
        }

        HotelRoomType roomType = booking.getRoomType();

        return new HotelBookingResponse(
                booking.getId(),
                booking.getBookingReference(),

                new HotelBookingResponse.HotelSummary(
                        roomType.getHotel().getId(),
                        roomType.getHotel().getName(),
                        roomType.getHotel().getSlug()
                ),

                new HotelBookingResponse.RoomTypeSummary(
                        roomType.getId(),
                        roomType.getName()
                ),

                booking.getCheckInDate(),
                booking.getCheckOutDate(),
                booking.getTotalNights(),

                booking.getAdults(),
                booking.getChildren(),
                booking.getRooms(),

                new HotelBookingResponse.PricingSummary(
                        booking.getCurrency(),
                        booking.getRoomBasePrice(),
                        booking.getExtraAdultPrice(),
                        booking.getExtraChildCharges(),
                        booking.getGrossAmount(),
                        booking.getDiscountAmount(),
                        booking.getTaxableAmount(),
                        booking.getTaxAmount(),
                        booking.getPlatformFeeAmount(),
                        booking.getTotalAmount(),
                        booking.getCouponCode()
                ),

                booking.getBookingStatus(),
                booking.getPaymentStatus(),
                booking.getHoldExpiresAt(),
                booking.getConfirmedAt(),
                booking.getCreatedAt()
        );
    }
}
