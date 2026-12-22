
package com.yatraflow.search.hotel.dto;

import com.yatraflow.admin.hotel.enums.HotelAmenity;
import com.yatraflow.admin.hotel.enums.HotelCategory;

import lombok.Builder;
import lombok.Getter;

import java.util.Set;

@Getter
@Builder
public class HotelSearchCriteria {

    private String destination;

    private Long locationId;

    private HotelCategory category;

    private Integer minStarRating;

    private Integer maxStarRating;

    private Set<HotelAmenity> amenities;
}
