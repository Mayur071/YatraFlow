
package com.yatraflow.customer.hotel.dto.request;

import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;

@Getter
@Setter
public class HotelPriceCalculationRequest {

    @NotNull(message = "Check-in date is required")
    @Future(message = "Check-in date must be in the future")
    private LocalDate checkInDate;

    @NotNull(message = "Check-out date is required")
    private LocalDate checkOutDate;

    @NotNull(message = "Adult count is required")
    @Min(value = 1, message = "At least one adult is required")
    private Integer adults;

    @NotNull(message = "Child count is required")
    @Min(value = 0, message = "Child count cannot be negative")
    private Integer children;

    @NotNull(message = "Room count is required")
    @Min(value = 1, message = "At least one room is required")
    private Integer rooms;

    @Size(max = 50, message = "Coupon code cannot exceed 50 characters")
    private String couponCode;
}
