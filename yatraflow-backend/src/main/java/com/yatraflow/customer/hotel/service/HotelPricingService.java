package com.yatraflow.customer.hotel.service;

import com.yatraflow.customer.hotel.dto.request.HotelPriceCalculationRequest;
import com.yatraflow.customer.hotel.dto.response.HotelPriceCalculationResponse;

public interface HotelPricingService {

    HotelPriceCalculationResponse calculatePrice(Long hotelId, Long roomTypeId, HotelPriceCalculationRequest request);
}
