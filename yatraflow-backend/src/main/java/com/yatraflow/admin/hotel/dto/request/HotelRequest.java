package com.yatraflow.admin.hotel.dto.request;

import com.yatraflow.admin.hotel.enums.HotelAmenity;
import com.yatraflow.admin.hotel.enums.HotelCategory;
import jakarta.validation.constraints.*;
import lombok.Data;

import java.time.LocalTime;
import java.util.Set;

@Data
public class HotelRequest {

    @NotBlank(message = "Hotel name is required")
    @Size(max = 150, message = "Hotel name must not exceed 150 characters")
    private String name;

    @Size(max = 2000, message = "Description must not exceed 2000 characters")
    private String description;

    @NotNull(message = "Hotel category is required")
    private HotelCategory category;

    @NotNull(message = "Location ID is required")
    private Long locationId;

    @NotBlank(message = "Hotel address is required")
    @Size(max = 255)
    private String address;

    @Size(max = 100)
    private String postalCode;

    @Email(message = "Please provide a valid email address")
    @Size(max = 100)
    private String contactEmail;

    @Size(max = 20)
    private String contactPhone;

    @Size(max = 255)
    private String websiteUrl;

    @Min(value = 1, message = "Star rating must be between 1 and 5")
    @Max(value = 5, message = "Star rating must be between 1 and 5")
    private Integer starRating;

    private Double latitude;

    private Double longitude;

    private LocalTime checkInTime;

    private LocalTime checkOutTime;

    private Set<HotelAmenity> amenities;
}
