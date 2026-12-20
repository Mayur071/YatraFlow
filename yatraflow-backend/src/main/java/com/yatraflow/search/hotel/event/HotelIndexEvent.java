package com.yatraflow.search.hotel.event;


public record HotelIndexEvent(
        Long hotelId,
        Operation operation
) {

    public enum Operation{

        INDEX, DELETE
    }
}
