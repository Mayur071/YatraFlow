package com.yatraflow.admin.hotel.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.List;

@Data
public class HotelBulkInventoryRequest {

    @NotEmpty(message = "Inventory entries are required")
    private List<@Valid HotelRoomInventoryRequest> inventories;
}
