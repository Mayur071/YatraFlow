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

    // Occupancy
    @NotNull(message = "Maximum occupancy is required")
    @Min(1)
    private Integer maxOccupancy;

    @NotNull(message = "Maximum adults is required")
    @Min(1)
    private Integer maxAdults;

    @NotNull(message = "Maximum children is required")
    @Min(0)
    private Integer maxChildren;

    @NotNull(message = "Included adults is required")
    @Min(0)
    private Integer includedAdults;

    @NotNull(message = "Included children is required")
    @Min(0)
    private Integer includedChildren;

    // Bed configuration
    @NotNull(message = "Bed count is required")
    @Min(1)
    private Integer bedCount;

    @Size(max = 100)
    private String bedDescription;

    // Inventory
    @NotNull(message = "Total room count is required")
    @Min(0)
    private Integer totalRooms;

    // Pricing
    @NotNull(message = "Base price is required")
    @DecimalMin("0.00")
    @Digits(integer = 10, fraction = 2)
    private BigDecimal basePricePerNight;

    @NotNull(message = "Extra adult price is required")
    @DecimalMin("0.00")
    @Digits(integer = 10, fraction = 2)
    private BigDecimal extraAdultPrice;

    @NotNull(message = "Extra child price is required")
    @DecimalMin("0.00")
    @Digits(integer = 10, fraction = 2)
    private BigDecimal extraChildPrice;

    private Boolean breakfastIncluded;

    private Boolean refundable;
}