package com.yatraflow.admin.hotel.dto.request;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

@Data
public class HotelImageReorderRequest {

    @NotEmpty(message = "Image order list cannot be empty")
    private List<@NotNull Long> imageIds;

}
