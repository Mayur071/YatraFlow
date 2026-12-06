package com.yatraflow.customer.hotel.dto.response;

import com.yatraflow.admin.hotel.enums.HotelAmenity;
import com.yatraflow.admin.hotel.enums.HotelCategory;

import java.util.Set;

public record CustomerHotelListResponse(

        Long hotelId,

        String slug,

        String name,

        HotelCategory category,

        Integer starRating,

        String locationName,

        String state,

        String country,

        String address,

        String featuredImageUrl,

        Set<HotelAmenity> amenities,

        Boolean featured

) {
}
