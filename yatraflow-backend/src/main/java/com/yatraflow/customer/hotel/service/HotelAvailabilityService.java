
package com.yatraflow.customer.hotel.service;

import com.yatraflow.customer.hotel.dto.request.HotelAvailabilityRequest;
import com.yatraflow.customer.hotel.dto.response.HotelAvailabilityResponse;

public interface HotelAvailabilityService {

    HotelAvailabilityResponse checkAvailability(
            Long hotelId,
            Long roomTypeId,
            HotelAvailabilityRequest request
    );
}
