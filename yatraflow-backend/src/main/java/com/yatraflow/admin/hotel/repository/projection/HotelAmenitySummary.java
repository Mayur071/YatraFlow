package com.yatraflow.admin.hotel.repository.projection;

import com.yatraflow.admin.hotel.enums.HotelAmenity;

public interface HotelAmenitySummary {

    Long getHotelId();

    HotelAmenity getAmenity();
}