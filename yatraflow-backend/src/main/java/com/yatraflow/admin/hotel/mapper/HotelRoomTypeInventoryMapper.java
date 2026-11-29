package com.yatraflow.admin.hotel.mapper;

import com.yatraflow.admin.hotel.dto.request.HotelRoomInventoryRequest;
import com.yatraflow.admin.hotel.dto.response.HotelRoomInventoryResponse;
import com.yatraflow.admin.hotel.entity.HotelRoomInventory;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.ReportingPolicy;

@Mapper(
        componentModel = "spring",
        unmappedTargetPolicy = ReportingPolicy.IGNORE
)
public interface HotelRoomTypeInventoryMapper {

    // HotelRoomInventoryRequest -> HotelRoomInventory (Create)
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "roomType", ignore = true)
    @Mapping(target = "bookedRooms", ignore = true)
    @Mapping(target = "reservedRooms", ignore = true)
    @Mapping(target = "blockedRooms", ignore = true)
    @Mapping(target = "version", ignore = true)
    HotelRoomInventory toEntity(
            HotelRoomInventoryRequest request
    );

    // HotelRoomInventoryRequest -> Existing Inventory (Update)
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "roomType", ignore = true)
    @Mapping(target = "inventoryDate", ignore = true)
    @Mapping(target = "bookedRooms", ignore = true)
    @Mapping(target = "reservedRooms", ignore = true)
    @Mapping(target = "blockedRooms", ignore = true)
    @Mapping(target = "version", ignore = true)
    void updateEntity(
            HotelRoomInventoryRequest request,
            @MappingTarget HotelRoomInventory inventory
    );

    // Inventory -> Response
    @Mapping(target = "hotelId", source = "roomType.hotel.id")
    @Mapping(target = "roomTypeId", source = "roomType.id")
    @Mapping(target = "availableRooms", source = "availableRooms")
    HotelRoomInventoryResponse toResponse(
            HotelRoomInventory inventory
    );
}
