package com.yatraflow.admin.hotel.dto.request;

import com.yatraflow.admin.hotel.enums.RoomTypeCategory;
import jakarta.validation.constraints.*;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class HotelRoomTypeRequest {

    @NotBlank(message = "Room type name is required")
    @Size(max = 100)
    private String name;

    @NotNull(message = "Room category is required")
    private RoomTypeCategory category;

    @Size(max = 2000)
    private String description;

    @NotNull(message = "Maximum occupancy is required")
    @Min(value = 1)
    private Integer maxOccupancy;

    @NotNull(message = "Bed count is required")
    @Min(value = 1)
    private Integer bedCount;

    @Size(max = 100)
    private String bedDescription;

    @NotNull(message = "Total room count is required")
    @Min(value = 0)
    private Integer totalRooms;

    @NotNull(message = "Base price is required")
    @DecimalMin(value = "0.00")
    @Digits(integer = 10, fraction = 2)
    private BigDecimal basePricePerNight;

    private Boolean breakfastIncluded;

    private Boolean refundable;
}
