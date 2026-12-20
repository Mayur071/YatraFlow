package com.yatraflow.admin.hotel.controller;

import com.yatraflow.admin.hotel.dto.request.*;
import com.yatraflow.admin.hotel.dto.response.*;
import com.yatraflow.admin.hotel.services.HotelService;

import com.yatraflow.search.hotel.service.HotelBulkReindexService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PagedModel;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@Tag(name = "Hotel Management", description = "Admin APIs for hotels, room types and inventory")
@SecurityRequirement(name = "bearerAuth")
@Validated
@RestController
@RequestMapping("/api/v1/admin/hotels")
@RequiredArgsConstructor
public class HotelController {

    private final HotelService hotelService;

    private final HotelBulkReindexService hotelBulkReindexService;

    // =========================================================
    // HOTEL CRUD
    // =========================================================

    @Operation(summary = "Create a new hotel")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Hotel created"),
            @ApiResponse(responseCode = "409", description = "Duplicate hotel name in location"),
            @ApiResponse(responseCode = "404", description = "Location not found")
    })
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping
    public ResponseEntity<HotelResponse> createHotel(
            @Valid @RequestBody HotelRequest request
    ) {
        HotelResponse response = hotelService.createHotel(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @Operation(summary = "Update an existing hotel")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Hotel updated"),
            @ApiResponse(responseCode = "404", description = "Hotel or location not found")
    })
    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/{hotelId}")
    public ResponseEntity<HotelResponse> updateHotel(
            @PathVariable @Positive Long hotelId,
            @Valid @RequestBody HotelRequest request
    ) {
        return ResponseEntity.ok(hotelService.updateHotel(hotelId, request));
    }

    @Operation(summary = "Get hotel by ID")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPPORT')")
    @GetMapping("/{hotelId}")
    public ResponseEntity<HotelResponse> getHotelById(
            @PathVariable @Positive Long hotelId
    ) {
        return ResponseEntity.ok(hotelService.getHotelById(hotelId));
    }

    @Operation(summary = "Get hotel by slug")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPPORT')")
    @GetMapping("/slug/{slug}")
    public ResponseEntity<HotelResponse> getHotelBySlug(
            @PathVariable String slug
    ) {
        return ResponseEntity.ok(hotelService.getHotelBySlug(slug));
    }

    @Operation(summary = "Search hotels with filters (paginated)")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPPORT')")
    @GetMapping
    public ResponseEntity<PagedModel<HotelResponse>> searchHotels(
            @Valid @ModelAttribute HotelSearchRequest request,
            @Parameter(description = "Pagination: page, size (max 100), sort")
            Pageable pageable
    ) {
        Page<HotelResponse> page = hotelService.searchHotels(request, pageable);
        return ResponseEntity.ok(new PagedModel<>(page)); // ✅ Safe serialization
    }

    @Operation(summary = "Delete a hotel (requires no linked room types)")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Deleted"),
            @ApiResponse(responseCode = "400", description = "Hotel has dependent room types")
    })
    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/{hotelId}")
    public ResponseEntity<Void> deleteHotel(
            @PathVariable @Positive Long hotelId
    ) {
        hotelService.deleteHotel(hotelId);
        return ResponseEntity.noContent().build();
    }

    // =========================================================
    // HOTEL STATUS / ACTIVATION / FEATURED
    // =========================================================

    @PreAuthorize("hasRole('ADMIN')")
    @PatchMapping("/{hotelId}/activate")
    public ResponseEntity<HotelResponse> activateHotel(
            @PathVariable @Positive Long hotelId
    ) {
        return ResponseEntity.ok(hotelService.activateHotel(hotelId));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PatchMapping("/{hotelId}/deactivate")
    public ResponseEntity<HotelResponse> deactivateHotel(
            @PathVariable @Positive Long hotelId
    ) {
        return ResponseEntity.ok(hotelService.deactivateHotel(hotelId));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PatchMapping("/{hotelId}/feature")
    public ResponseEntity<HotelResponse> featureHotel(
            @PathVariable @Positive Long hotelId
    ) {
        return ResponseEntity.ok(hotelService.featureHotel(hotelId));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PatchMapping("/{hotelId}/unfeature")
    public ResponseEntity<HotelResponse> unfeatureHotel(
            @PathVariable @Positive Long hotelId
    ) {
        return ResponseEntity.ok(hotelService.unfeatureHotel(hotelId));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PatchMapping("/{hotelId}/status")
    public ResponseEntity<HotelResponse> updateHotelStatus(
            @PathVariable @Positive Long hotelId,
            @Valid @RequestBody HotelStatusUpdateRequest request
    ) {
        return ResponseEntity.ok(hotelService.updateHotelStatus(hotelId, request));
    }

    // =========================================================
    // HOTEL IMAGE MANAGEMENT
    // =========================================================

    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/{hotelId}/images")
    public ResponseEntity<List<HotelImageResponse>> addHotelImages(
            @PathVariable @Positive Long hotelId,
            @Valid @RequestBody List<HotelImageRequest> requests
    ) {
        List<HotelImageResponse> response = hotelService.addHotelImages(hotelId, requests);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/{hotelId}/images/{imageId}")
    public ResponseEntity<HotelImageResponse> updateHotelImage(
            @PathVariable @Positive Long hotelId,
            @PathVariable @Positive Long imageId,
            @Valid @RequestBody HotelImageRequest request
    ) {
        return ResponseEntity.ok(hotelService.updateHotelImage(hotelId, imageId, request));
    }

    @PreAuthorize("hasAnyRole('ADMIN', 'SUPPORT')")
    @GetMapping("/{hotelId}/images/{imageId}")
    public ResponseEntity<HotelImageResponse> getHotelImageById(
            @PathVariable @Positive Long hotelId,
            @PathVariable @Positive Long imageId
    ) {
        return ResponseEntity.ok(hotelService.getHotelImageById(hotelId, imageId));
    }

    @PreAuthorize("hasAnyRole('ADMIN', 'SUPPORT')")
    @GetMapping("/{hotelId}/images")
    public ResponseEntity<List<HotelImageResponse>> getHotelImages(
            @PathVariable @Positive Long hotelId
    ) {
        return ResponseEntity.ok(hotelService.getHotelImages(hotelId));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PatchMapping("/{hotelId}/images/{imageId}/featured")
    public ResponseEntity<HotelImageResponse> setFeaturedHotelImage(
            @PathVariable @Positive Long hotelId,
            @PathVariable @Positive Long imageId
    ) {
        return ResponseEntity.ok(hotelService.setFeaturedHotelImage(hotelId, imageId));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/{hotelId}/images/reorder")
    public ResponseEntity<List<HotelImageResponse>> reorderHotelImages(
            @PathVariable @Positive Long hotelId,
            @Valid @RequestBody HotelImageReorderRequest request
    ) {
        return ResponseEntity.ok(hotelService.reorderHotelImages(hotelId, request));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/{hotelId}/images/{imageId}")
    public ResponseEntity<Void> removeHotelImage(
            @PathVariable @Positive Long hotelId,
            @PathVariable @Positive Long imageId
    ) {
        hotelService.removeHotelImage(hotelId, imageId);
        return ResponseEntity.noContent().build();
    }

    // =========================================================
    // ROOM TYPE MANAGEMENT
    // =========================================================

    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/{hotelId}/room-types")
    public ResponseEntity<HotelRoomTypeResponse> addRoomType(
            @PathVariable @Positive Long hotelId,
            @Valid @RequestBody HotelRoomTypeRequest request
    ) {
        HotelRoomTypeResponse response = hotelService.addRoomType(hotelId, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/{hotelId}/room-types/{roomTypeId}")
    public ResponseEntity<HotelRoomTypeResponse> updateRoomType(
            @PathVariable @Positive Long hotelId,
            @PathVariable @Positive Long roomTypeId,
            @Valid @RequestBody HotelRoomTypeRequest request
    ) {
        return ResponseEntity.ok(hotelService.updateRoomType(hotelId, roomTypeId, request));
    }

    @PreAuthorize("hasAnyRole('ADMIN', 'SUPPORT')")
    @GetMapping("/{hotelId}/room-types/{roomTypeId}")
    public ResponseEntity<HotelRoomTypeResponse> getRoomTypeById(
            @PathVariable @Positive Long hotelId,
            @PathVariable @Positive Long roomTypeId
    ) {
        return ResponseEntity.ok(hotelService.getRoomTypeById(hotelId, roomTypeId));
    }

    @PreAuthorize("hasAnyRole('ADMIN', 'SUPPORT')")
    @GetMapping("/{hotelId}/room-types")
    public ResponseEntity<List<HotelRoomTypeResponse>> getRoomTypesByHotel(
            @PathVariable @Positive Long hotelId
    ) {
        return ResponseEntity.ok(hotelService.getRoomTypesByHotel(hotelId));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/{hotelId}/room-types/{roomTypeId}")
    public ResponseEntity<Void> deleteRoomType(
            @PathVariable @Positive Long hotelId,
            @PathVariable @Positive Long roomTypeId
    ) {
        hotelService.deleteRoomType(hotelId, roomTypeId);
        return ResponseEntity.noContent().build();
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PatchMapping("/{hotelId}/room-types/{roomTypeId}/activate")
    public ResponseEntity<HotelRoomTypeResponse> activateRoomType(
            @PathVariable @Positive Long hotelId,
            @PathVariable @Positive Long roomTypeId
    ) {
        return ResponseEntity.ok(hotelService.activateRoomType(hotelId, roomTypeId));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PatchMapping("/{hotelId}/room-types/{roomTypeId}/deactivate")
    public ResponseEntity<HotelRoomTypeResponse> deactivateRoomType(
            @PathVariable @Positive Long hotelId,
            @PathVariable @Positive Long roomTypeId
    ) {
        return ResponseEntity.ok(hotelService.deactivateRoomType(hotelId, roomTypeId));
    }

    // =========================================================
    // ROOM INVENTORY MANAGEMENT
    // =========================================================

    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/{hotelId}/room-types/{roomTypeId}/inventory")
    public ResponseEntity<HotelRoomInventoryResponse> createRoomInventory(
            @PathVariable @Positive Long hotelId,
            @PathVariable @Positive Long roomTypeId,
            @Valid @RequestBody HotelRoomInventoryRequest request
    ) {
        HotelRoomInventoryResponse response =
                hotelService.createRoomInventory(hotelId, roomTypeId, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/{hotelId}/room-types/{roomTypeId}/inventory/{inventoryId}")
    public ResponseEntity<HotelRoomInventoryResponse> updateRoomInventory(
            @PathVariable @Positive Long hotelId,
            @PathVariable @Positive Long roomTypeId,
            @PathVariable @Positive Long inventoryId,
            @Valid @RequestBody HotelRoomInventoryRequest request
    ) {
        return ResponseEntity.ok(
                hotelService.updateRoomInventory(hotelId, roomTypeId, inventoryId, request)
        );
    }

    @PreAuthorize("hasAnyRole('ADMIN', 'SUPPORT')")
    @GetMapping("/{hotelId}/room-types/{roomTypeId}/inventory/{inventoryId}")
    public ResponseEntity<HotelRoomInventoryResponse> getRoomInventoryById(
            @PathVariable @Positive Long hotelId,
            @PathVariable @Positive Long roomTypeId,
            @PathVariable @Positive Long inventoryId
    ) {
        return ResponseEntity.ok(
                hotelService.getRoomInventoryById(hotelId, roomTypeId, inventoryId)
        );
    }

    @PreAuthorize("hasAnyRole('ADMIN', 'SUPPORT')")
    @GetMapping("/{hotelId}/room-types/{roomTypeId}/inventory")
    public ResponseEntity<List<HotelRoomInventoryResponse>> getRoomInventory(
            @PathVariable @Positive Long hotelId,
            @PathVariable @Positive Long roomTypeId
    ) {
        return ResponseEntity.ok(hotelService.getRoomInventory(hotelId, roomTypeId));
    }

    @Operation(summary = "Get inventory within a date range")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPPORT')")
    @GetMapping("/{hotelId}/room-types/{roomTypeId}/inventory/date-range") // ✅ Renamed: avoids {inventoryId} shadowing
    public ResponseEntity<List<HotelRoomInventoryResponse>> getRoomInventoryByDateRange(
            @PathVariable @Positive Long hotelId,
            @PathVariable @Positive Long roomTypeId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate
    ) {
        return ResponseEntity.ok(
                hotelService.getRoomInventoryByDateRange(hotelId, roomTypeId, startDate, endDate)
        );
    }

    @Operation(summary = "Bulk create/update inventory (max 100 entries)")
    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/{hotelId}/room-types/{roomTypeId}/inventory/bulk")
    public ResponseEntity<List<HotelRoomInventoryResponse>> bulkUpdateInventory(
            @PathVariable @Positive Long hotelId,
            @PathVariable @Positive Long roomTypeId,
            @Valid @RequestBody HotelBulkInventoryRequest request
    ) {
        return ResponseEntity.ok(
                hotelService.bulkUpdateInventory(hotelId, roomTypeId, request)
        );
    }

    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/{hotelId}/room-types/{roomTypeId}/inventory/{inventoryId}")
    public ResponseEntity<Void> deleteRoomInventory(
            @PathVariable @Positive Long hotelId,
            @PathVariable @Positive Long roomTypeId,
            @PathVariable @Positive Long inventoryId
    ) {
        hotelService.deleteRoomInventory(hotelId, roomTypeId, inventoryId);
        return ResponseEntity.noContent().build();
    }


    @Operation(summary = "Upload a hotel image to Cloudinary")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Hotel image uploaded"),
            @ApiResponse(responseCode = "400", description = "Invalid image"),
            @ApiResponse(responseCode = "404", description = "Hotel not found")
    })
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping(
            value = "/{hotelId}/images/upload",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE
    )
    public ResponseEntity<HotelImageResponse> uploadHotelImage(
            @PathVariable @Positive Long hotelId,
            @Valid @ModelAttribute HotelImageUploadRequest request
    ) {

        HotelImageResponse response = hotelService.uploadHotelImage(
                hotelId,
                request
        );

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

// =========================================================
// ELASTICSEARCH INDEX MANAGEMENT
// =========================================================



    @Operation(
            summary = "Reindex all hotels in Elasticsearch",
            description = "Synchronizes all hotel records from PostgreSQL to Elasticsearch."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Hotel reindexing completed"),
            @ApiResponse(responseCode = "403", description = "Admin access required")
    })
//    @PreAuthorize("hasRole('ADMIN'")
    @PostMapping("/search/reindex")
    public ResponseEntity<Map<String, Object>> reindexHotels() {

        long indexedCount = hotelBulkReindexService.reindexAllHotels();

        return ResponseEntity.ok(Map.of(
                "message", "Hotel reindexing completed successfully.",
                "indexedCount", indexedCount
        ));
    }
}