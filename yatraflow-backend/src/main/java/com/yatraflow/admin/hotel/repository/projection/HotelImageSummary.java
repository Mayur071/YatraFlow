package com.yatraflow.admin.hotel.repository.projection;

public interface HotelImageSummary {

    Long getHotelId();

    String getImageUrl();

    Boolean getFeatured();

    Integer getDisplayOrder();
}