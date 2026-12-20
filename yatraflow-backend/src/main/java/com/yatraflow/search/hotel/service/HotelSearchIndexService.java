package com.yatraflow.search.hotel.service;

public interface HotelSearchIndexService {

    void indexHotel(Long hotelId);

    void removeHotel(Long hotelId);
}
