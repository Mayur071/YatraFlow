package com.yatraflow.admin.hotel.dto.request;

import jakarta.validation.constraints.*;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
public class HotelRoomInventoryRequest {



    @NotNull(message = "Inventory date is required")
    @FutureOrPresent(message = "Inventory date cannot be in the past")
    private LocalDate inventoryDate;

    @NotNull(message = "Total rooms are required")
    @Min(value = 0)
    private Integer totalRooms;

    @NotNull(message = "Price is required")
    @DecimalMin(value = "0.00")
    @Digits(integer = 10, fraction = 2)
    private BigDecimal pricePerNight;
}
