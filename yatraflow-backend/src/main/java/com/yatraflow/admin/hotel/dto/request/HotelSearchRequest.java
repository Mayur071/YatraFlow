package com.yatraflow.admin.hotel.dto.request;

import com.yatraflow.admin.hotel.enums.HotelAmenity;
import com.yatraflow.admin.hotel.enums.HotelCategory;
import com.yatraflow.admin.hotel.enums.HotelStatus;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.Set;

@Data
public class HotelSearchRequest {

    @Size(max = 150, message = "Search keyword must not exceed 150 characters")
    private String search;

    private Long locationId;

    private HotelCategory category;

    private HotelStatus status;

    private Boolean active;

    private Boolean featured;

    @Min(value = 1)
    @Max(value = 5)
    private Integer minStarRating;

    @Min(value = 1)
    @Max(value = 5)
    private Integer maxStarRating;

    private Set<HotelAmenity> amenities;
}
