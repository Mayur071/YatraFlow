package com.yatraflow.customer.hotel.booking.service;

import java.time.LocalDate;

public interface HotelInventoryReservationService {

    void reserveRooms(
            Long roomTypeId,
            LocalDate checkInDate,
            LocalDate checkOutDate,
            Integer requestedRooms
    );

    void releaseReservedRooms(
            Long roomTypeId,
            LocalDate checkInDate,
            LocalDate checkOutDate,
            Integer roomsToRelease
    );

    void confirmReservedRooms(
            Long roomTypeId,
            LocalDate checkInDate,
            LocalDate checkOutDate,
            Integer roomsToConfirm
    );
}
