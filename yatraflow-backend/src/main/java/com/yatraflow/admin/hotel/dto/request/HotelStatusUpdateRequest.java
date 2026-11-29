package com.yatraflow.admin.hotel.dto.request;

import com.yatraflow.admin.hotel.enums.HotelStatus;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class HotelStatusUpdateRequest {

    @NotBlank(message = "Image URL is required")
    @Size(max = 500)
    private String imageUrl;

    @Size(max = 255)
    private String altText;

    @Min(value = 0, message = "Display order cannot be negative")
    private Integer displayOrder;

    private Boolean featured;
}
