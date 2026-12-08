
package com.yatraflow.admin.hotel.dto.request;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;
import org.springframework.web.multipart.MultipartFile;

@Data
public class HotelImageUploadRequest {

    @NotNull(message = "Image file is required")
    private MultipartFile file;

    @Size(max = 255, message = "Alt text cannot exceed 255 characters")
    private String altText;

    @Min(value = 0, message = "Display order cannot be negative")
    private Integer displayOrder;

    private Boolean featured;
}
