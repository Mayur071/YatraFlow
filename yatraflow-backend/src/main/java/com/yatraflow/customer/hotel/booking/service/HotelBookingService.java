package com.yatraflow.customer.hotel.booking.service;

import com.yatraflow.customer.hotel.booking.dto.request.CreateHotelBookingRequest;
import com.yatraflow.customer.hotel.booking.dto.request.HotelBookingSearchRequest;
import com.yatraflow.customer.hotel.booking.dto.response.HotelBookingResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface HotelBookingService {


    HotelBookingResponse createBooking(
            Long hotelId,
            Long roomTypeId,
            CreateHotelBookingRequest request
    );

    HotelBookingResponse getBookingDetails(String bookingReference);

    Page<HotelBookingResponse> getMyBookings(HotelBookingSearchRequest request);

    HotelBookingResponse cancelBooking(String bookingReference);

    HotelBookingResponse confirmBooking(String bookingReference);
}
