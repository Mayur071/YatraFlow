
package com.yatraflow.customer.hotel.dto.response;

import com.yatraflow.admin.hotel.enums.HotelAmenity;
import com.yatraflow.admin.hotel.enums.HotelCategory;

import java.math.BigDecimal;
import java.time.LocalTime;
import java.util.List;
import java.util.Set;

public record CustomerHotelDetailsResponse(

        Long hotelId,

        String slug,

        String name,

        String description,

        HotelCategory category,

        Integer starRating,

        // Location details
        LocationDetails location,

        // Hotel address
        String address,

        String postalCode,

        // Contact details
        String contactEmail,

        String contactPhone,

        String websiteUrl,

        // Hotel coordinates
        Double latitude,

        Double longitude,

        // Check-in / Check-out
        LocalTime checkInTime,

        LocalTime checkOutTime,

        // Hotel amenities
        Set<HotelAmenity> amenities,

        // Hotel image gallery
        List<HotelImageDetails> images,

        Boolean featured

) {

    public record LocationDetails(

            Long locationId,

            String name,

            String displayName,

            String state,

            String country,

            String countryCode,

            BigDecimal latitude,

            BigDecimal longitude

    ) {}

    public record HotelImageDetails(

            Long imageId,

            String imageUrl,

            String altText,

            Integer displayOrder,

            Boolean featured

    ) {}

}
