package com.yatraflow.admin.hotel.dto.response;

import com.yatraflow.admin.hotel.enums.HotelAmenity;
import com.yatraflow.admin.hotel.enums.HotelCategory;
import com.yatraflow.admin.hotel.enums.HotelStatus;

import java.time.Instant;
import java.time.LocalTime;
import java.util.Set;

public record HotelResponse (

        Long id,
        String hotelCode,
        String slug,
        String name,
        String description,
        HotelCategory category,
        HotelStatus status,
        Long locationId,
        String address,
        Double latitude,
        Double longitude,
        LocalTime checkInTime,
        LocalTime checkOutTime,
        String postalCode,
        String contactEmail,
        String contactPhone,
        String websiteUrl,
        Integer starRating,
        Set<HotelAmenity> amenities,
        Boolean featured,
        Boolean active,
        Instant createdAt,
        Instant updatedAt

){
}
