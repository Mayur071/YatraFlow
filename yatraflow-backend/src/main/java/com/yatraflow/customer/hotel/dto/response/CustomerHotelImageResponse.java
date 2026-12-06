package com.yatraflow.customer.hotel.dto.response;

public record CustomerHotelImageResponse(

        Long imageId,

        String imageUrl,

        String altText,

        Integer displayOrder,

        Boolean featured

) {
}