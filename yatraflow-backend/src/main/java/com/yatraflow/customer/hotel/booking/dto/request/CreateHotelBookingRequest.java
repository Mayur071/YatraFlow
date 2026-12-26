package com.yatraflow.customer.hotel.booking.dto.request;

import jakarta.validation.constraints.*;
import lombok.*;

import java.time.LocalDate;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateHotelBookingRequest {

    @NotNull(message = "Check-in date is required")
    @Future(message = "Check-in date must be in the future")
    private LocalDate checkInDate;

    @NotNull(message = "Check-out date is required")
    private LocalDate checkOutDate;

    @NotNull(message = "Adult count is required")
    @Min(value = 1, message = "At least one adult is required")
    @Max(value = 20, message = "Maximum 20 adults allowed")
    private Integer adults;

    @NotNull(message = "Child count is required")
    @Min(value = 0, message = "Children cannot be negative")
    @Max(value = 20, message = "Maximum 20 children allowed")
    private Integer children;

    @NotNull(message = "Room count is required")
    @Min(value = 1, message = "At least one room is required")
    @Max(value = 10, message = "Maximum 10 rooms allowed")
    private Integer rooms;

    @Size(max = 50, message = "Coupon code cannot exceed 50 characters")
    private String couponCode;

    @AssertTrue(message = "Check-out date must be after check-in date")
    public boolean isValidStayDuration() {

        if (checkInDate == null || checkOutDate == null) {
            return true;
        }

        return checkOutDate.isAfter(checkInDate);
    }
}