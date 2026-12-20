package com.yatraflow.search.hotel.event;

import jdk.dynalink.Operation;

public record HotelIndexEvent(
        Long hotelId,
        Operation operation
) {

    public enum Operation{

        INDEX, DELETE
    }
}
