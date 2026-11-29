package com.yatraflow.admin.hotel.mapper;

import com.yatraflow.admin.hotel.dto.request.HotelRequest;
import com.yatraflow.admin.hotel.dto.response.HotelResponse;
import com.yatraflow.admin.hotel.entity.Hotel;
import com.yatraflow.admin.location.entity.Location;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface HotelMapper {

    // ==================== CREATE ====================

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "hotelCode", ignore = true)
    @Mapping(target = "slug", ignore = true)
    @Mapping(target = "location", source = "location")
    @Mapping(target = "name", source = "request.name")
    @Mapping(target = "latitude", source = "request.latitude")
    @Mapping(target = "longitude", source = "request.longitude")
    @Mapping(target = "status", constant = "UNDER_REVIEW")
    @Mapping(target = "featured", ignore = true)
    @Mapping(target = "active", ignore = true)
    @Mapping(target = "roomTypes", ignore = true)
    @Mapping(target = "images", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    Hotel toEntity(HotelRequest request, Location location);


    // ==================== UPDATE ====================

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "hotelCode", ignore = true)
    @Mapping(target = "slug", ignore = true)
    @Mapping(target = "location", ignore = true)
    @Mapping(target = "status", ignore = true)
    @Mapping(target = "featured", ignore = true)
    @Mapping(target = "active", ignore = true)
    @Mapping(target = "roomTypes", ignore = true)
    @Mapping(target = "images", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    void updateEntityFromRequest(
            HotelRequest request,
            @MappingTarget Hotel hotel
    );


    // ==================== RESPONSE ====================

    @Mapping(target = "locationId", source = "location.id")
    HotelResponse toResponse(Hotel hotel);
}