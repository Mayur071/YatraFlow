package com.yatraflow.admin.hotel.dto.response;

public record HotelImageResponse(
        Long id,
        Long hotelId,
        String imageUrl,
        String altText,
        Integer displayOrder,
        Boolean featured
) {
}
