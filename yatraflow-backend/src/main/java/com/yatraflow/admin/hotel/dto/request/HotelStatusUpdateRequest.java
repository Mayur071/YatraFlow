package com.yatraflow.admin.hotel.dto.request;

import com.yatraflow.admin.hotel.enums.HotelStatus;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class HotelStatusUpdateRequest {

    @NotNull(message = "Hotel status is required")
    private HotelStatus status;

}
