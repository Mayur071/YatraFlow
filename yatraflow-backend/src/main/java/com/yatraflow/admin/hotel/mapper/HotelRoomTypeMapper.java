package com.yatraflow.admin.hotel.mapper;

import com.yatraflow.admin.hotel.dto.request.HotelRoomTypeRequest;
import com.yatraflow.admin.hotel.dto.response.HotelRoomTypeResponse;
import com.yatraflow.admin.hotel.entity.Hotel;
import com.yatraflow.admin.hotel.entity.HotelRoomType;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.ReportingPolicy;

@Mapper(
        componentModel = "spring",
        unmappedTargetPolicy = ReportingPolicy.IGNORE
)
public interface HotelRoomTypeMapper {

    // HotelRoomTypeRequest -> HotelRoomType (Create)
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "roomTypeCode", ignore = true)
    @Mapping(target = "hotel", source = "hotel")
    @Mapping(target = "active", ignore = true)
    @Mapping(target = "inventory", ignore = true)
    @Mapping(target = "name", source = "request.name")
    @Mapping(target = "description", source = "request.description")
    @Mapping(target = "category", source = "request.category")
    HotelRoomType toEntity(
            HotelRoomTypeRequest request,
            Hotel hotel
    );

    // HotelRoomTypeRequest -> Existing HotelRoomType (Update)
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "roomTypeCode", ignore = true)
    @Mapping(target = "hotel", ignore = true)
    @Mapping(target = "active", ignore = true)
    @Mapping(target = "inventory", ignore = true)
    void updateEntity(
            HotelRoomTypeRequest request,
            @MappingTarget HotelRoomType roomType
    );

    // HotelRoomType -> HotelRoomTypeResponse
    @Mapping(target = "hotelId", source = "hotel.id")
    HotelRoomTypeResponse toResponse(HotelRoomType roomType);
}