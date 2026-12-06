
package com.yatraflow.customer.hotel.service;

import com.yatraflow.customer.hotel.dto.request.CustomerHotelSearchRequest;
import com.yatraflow.customer.hotel.dto.request.CustomerRoomAvailabilityRequest;
import com.yatraflow.customer.hotel.dto.response.*;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface CustomerHotelService {

    Page<CustomerHotelListResponse> searchHotels(
            CustomerHotelSearchRequest request,
            Pageable pageable
    );

    CustomerHotelDetailsResponse getHotelDetails(Long id);

    List<CustomerHotelRoomTypeResponse> getHotelRoomTypes(Long hotelId);

    CustomerRoomAvailabilityResponse checkRoomAvailability(
            Long hotelId,
            Long roomTypeId,
            CustomerRoomAvailabilityRequest request
    );

    List<CustomerHotelImageResponse> getHotelImages(Long hotelId);
}
