package com.yatraflow.admin.hotel.mapper;

import com.yatraflow.admin.hotel.dto.request.HotelImageRequest;
import com.yatraflow.admin.hotel.dto.response.HotelImageResponse;
import com.yatraflow.admin.hotel.entity.Hotel;
import com.yatraflow.admin.hotel.entity.HotelImage;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.ReportingPolicy;

@Mapper(
         componentModel = "spring",
        unmappedTargetPolicy = ReportingPolicy.IGNORE
)
public interface HotelImageMapper {

    // HotelImageRequest -> HotelImage (Create)
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "hotel", source = "hotel")
    @Mapping(target = "displayOrder", ignore = true)
    @Mapping(target = "featured", ignore = true)
    HotelImage toEntity(
            HotelImageRequest request,
            Hotel hotel
    );

    // HotelImageRequest -> Existing HotelImage (Update)
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "hotel", ignore = true)
    @Mapping(target = "displayOrder", ignore = true)
    @Mapping(target = "featured", ignore = true)

    void updateEntity(
            HotelImageRequest request,
            @MappingTarget HotelImage hotelImage
    );

    // HotelImage -> HotelImageResponse
    @Mapping(target = "hotelId",source = "hotel.id")
    HotelImageResponse toResponse(HotelImage hotelImage);
}
