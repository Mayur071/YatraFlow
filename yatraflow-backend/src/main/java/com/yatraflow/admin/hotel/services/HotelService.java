package com.yatraflow.admin.hotel.services;

import com.yatraflow.admin.hotel.dto.request.*;
import com.yatraflow.admin.hotel.dto.response.HotelImageResponse;
import com.yatraflow.admin.hotel.dto.response.HotelResponse;
import com.yatraflow.admin.hotel.dto.response.HotelRoomInventoryResponse;
import com.yatraflow.admin.hotel.dto.response.HotelRoomTypeResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.time.LocalDate;
import java.util.List;

public interface HotelService {

    // ==================== HOTEL MANAGEMENT ====================

    HotelResponse createHotel(HotelRequest request);

    HotelResponse updateHotel(Long hotelId, HotelRequest request);

    HotelResponse getHotelById(Long hotelId);

    HotelResponse getHotelBySlug(String slug);

    Page<HotelResponse> searchHotels(
            HotelSearchRequest request,
            Pageable pageable
    );

    void deleteHotel(Long hotelId);

    HotelResponse activateHotel(Long hotelId);

    HotelResponse deactivateHotel(Long hotelId);

    HotelResponse featureHotel(Long hotelId);

    HotelResponse unfeatureHotel(Long hotelId);

    HotelResponse updateHotelStatus(
            Long hotelId,
            HotelStatusUpdateRequest request
    );


    // ==================== HOTEL IMAGE MANAGEMENT ====================

    List<HotelImageResponse> addHotelImages(
            Long hotelId,
            List<HotelImageRequest> requests
    );

    HotelImageResponse updateHotelImage(
            Long hotelId,
            Long imageId,
            HotelImageRequest request
    );

    HotelImageResponse getHotelImageById(
            Long hotelId,
            Long imageId
    );

    List<HotelImageResponse> getHotelImages(Long hotelId);

    HotelImageResponse setFeaturedHotelImage(
            Long hotelId,
            Long imageId
    );

    List<HotelImageResponse> reorderHotelImages(
            Long hotelId,
            HotelImageReorderRequest request
    );

    void removeHotelImage(
            Long hotelId,
            Long imageId
    );


    // ==================== ROOM TYPE MANAGEMENT ====================

    HotelRoomTypeResponse addRoomType(
            Long hotelId,
            HotelRoomTypeRequest request
    );

    HotelRoomTypeResponse updateRoomType(
            Long hotelId,
            Long roomTypeId,
            HotelRoomTypeRequest request
    );

    HotelRoomTypeResponse getRoomTypeById(
            Long hotelId,
            Long roomTypeId
    );

    List<HotelRoomTypeResponse> getRoomTypesByHotel(
            Long hotelId
    );

    void deleteRoomType(
            Long hotelId,
            Long roomTypeId
    );

    HotelRoomTypeResponse activateRoomType(
            Long hotelId,
            Long roomTypeId
    );

    HotelRoomTypeResponse deactivateRoomType(
            Long hotelId,
            Long roomTypeId
    );


    // ==================== ROOM INVENTORY MANAGEMENT ====================

    HotelRoomInventoryResponse createRoomInventory(
            Long hotelId,
            Long roomTypeId,
            HotelRoomInventoryRequest request
    );

    HotelRoomInventoryResponse updateRoomInventory(
            Long hotelId,
            Long roomTypeId,
            Long inventoryId,
            HotelRoomInventoryRequest request
    );

    HotelRoomInventoryResponse getRoomInventoryById(
            Long hotelId,
            Long roomTypeId,
            Long inventoryId
    );

    List<HotelRoomInventoryResponse> getRoomInventory(
            Long hotelId,
            Long roomTypeId
    );

    List<HotelRoomInventoryResponse> getRoomInventoryByDateRange(
            Long hotelId,
            Long roomTypeId,
            LocalDate startDate,
            LocalDate endDate
    );

    List<HotelRoomInventoryResponse> bulkUpdateInventory(
            Long hotelId,
            Long roomTypeId,
            HotelBulkInventoryRequest request
    );

    void deleteRoomInventory(
            Long hotelId,
            Long roomTypeId,
            Long inventoryId
    );


    HotelImageResponse uploadHotelImage(
            Long hotelId,
            HotelImageUploadRequest request
    );
}
