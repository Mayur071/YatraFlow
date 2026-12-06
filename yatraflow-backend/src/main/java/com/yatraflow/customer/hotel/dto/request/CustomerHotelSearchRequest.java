package com.yatraflow.customer.hotel.dto.request;

import com.yatraflow.admin.hotel.enums.HotelAmenity;
import com.yatraflow.admin.hotel.enums.HotelCategory;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.util.Set;

@Getter
@Setter
public class CustomerHotelSearchRequest {


    @Size(max = 150, message = "Destination must not exceed 150 characters")
    private String destination;

    private Long locationId;

    private HotelCategory category;

    @Min(value = 1, message = "Minimum star rating must be between 1 and 5")
    @Max(value = 5, message = "Minimum star rating must be between 1 and 5")
    private Integer minStarRating;

    @Min(value = 1, message = "Maximum star rating must be between 1 and 5")
    @Max(value = 5, message = "Maximum star rating must be between 1 and 5")
    private Integer maxStarRating;

    private Set<HotelAmenity> amenities;
}
