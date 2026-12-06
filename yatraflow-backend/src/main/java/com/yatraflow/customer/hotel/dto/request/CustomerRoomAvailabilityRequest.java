package com.yatraflow.customer.hotel.dto.request;

import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

public record CustomerRoomAvailabilityRequest(

        @NotNull(message = "Check-in date is required")
        @FutureOrPresent(message = "Check-in date cannot be in the past")
        LocalDate checkInDate,

        @NotNull(message = "Check-out date is required")
        @Future(message = "Check-out date must be in the future")
        LocalDate checkOutDate,

        @NotNull(message = "Number of adults is required")
        @Min(value = 1, message = "At least one adult is required")
        Integer adults,

        @NotNull(message = "Number of children is required")
        @Min(value = 0, message = "Number of children cannot be negative")
        Integer children,

        @NotNull(message = "Number of rooms is required")
        @Min(value = 1, message = "At least one room must be requested")
        Integer roomsRequired

) {
}