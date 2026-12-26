package com.yatraflow.customer.hotel.controller;

import com.yatraflow.customer.hotel.dto.request.CustomerHotelSearchRequest;
import com.yatraflow.customer.hotel.dto.request.CustomerRoomAvailabilityRequest;
import com.yatraflow.customer.hotel.dto.request.HotelPriceCalculationRequest;
import com.yatraflow.customer.hotel.dto.response.*;
import com.yatraflow.customer.hotel.service.CustomerHotelService;
import com.yatraflow.customer.hotel.service.HotelPricingService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PagedModel;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RequiredArgsConstructor
@RestController
@RequestMapping("/api/v1/customer/hotels")
public class CustomerHotelController {

    private final CustomerHotelService customerHotelService;

    private final HotelPricingService hotelPricingService;

    // =========================================================
    // HOTEL SEARCH / LISTING
    // =========================================================


    @Operation(
            summary = "Search hotels",
            description = """
                    Search active hotels using destination, location,
                    category, star rating and amenities filters.
                    Results are paginated and support controlled sorting.
                    """
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Hotels retrieved successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid search or pagination parameters")
    })
    @GetMapping
    public ResponseEntity<PagedModel<CustomerHotelListResponse>> searchHotels(

            @ModelAttribute
            CustomerHotelSearchRequest request,

            @Parameter(description = "Page number (zero-based)")
            @RequestParam(defaultValue = "0")
            @Min(value = 0, message = "Page number cannot be negative")
            int page,

            @Parameter(description = "Number of results per page (maximum 50)")
            @RequestParam(defaultValue = "12")
            @Min(value = 1, message = "Page size must be at least 1")
            @Max(value = 50, message = "Page size cannot exceed 50")
            int size,

            @Parameter(description = "Sort field: name, starRating or createdAt")
            @RequestParam(defaultValue = "createdAt")
            @Pattern(
                    regexp = "name|starRating|createdAt",
                    message = "Unsupported sort field. Allowed values: name, starRating, createdAt"
            )
            String sortBy,

            @Parameter(description = "Sort direction: ASC or DESC")
            @RequestParam(defaultValue = "DESC")
            Sort.Direction direction
    ) {

        Sort sort = Sort.by(direction, sortBy);

        PageRequest pageable = PageRequest.of(page, size, sort);

        Page<CustomerHotelListResponse> hotelPage = customerHotelService.searchHotels(request, pageable);

        return ResponseEntity.ok(new PagedModel<>(hotelPage));
    }


    @GetMapping("/{hotelId}/rooms")
    @Operation(
            summary = "Get hotel room types",
            description = "Retrieves all active room types for a publicly available hotel"
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Room types retrieved successfully"),
            @ApiResponse(responseCode = "404", description = "Hotel not found")
    })
    public ResponseEntity<List<CustomerHotelRoomTypeResponse>> getHotelRoomTypes(
            @PathVariable @Positive Long hotelId
    ) {
        List<CustomerHotelRoomTypeResponse> response =
                customerHotelService.getHotelRoomTypes(hotelId);

        return ResponseEntity.ok(response);
    }


    @PostMapping("/{hotelId}/room-types/{roomTypeId}/availability")
    @Operation(
            summary = "Check room availability",
            description = "Checks room availability for the selected dates and guest configuration"
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Availability checked successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid availability request"),
            @ApiResponse(responseCode = "404", description = "Hotel or room type not found")
    })
    public ResponseEntity<CustomerRoomAvailabilityResponse> checkRoomAvailability(

            @PathVariable("hotelId")
            @Positive(message = "Hotel ID must be greater than zero")
            Long hotelId,

            @PathVariable("roomTypeId")
            @Positive(message = "Room type ID must be greater than zero")
            Long roomTypeId,

            @Valid @RequestBody
            CustomerRoomAvailabilityRequest request

    ) {

        CustomerRoomAvailabilityResponse response =
                customerHotelService.checkRoomAvailability(
                        hotelId,
                        roomTypeId,
                        request
                );

        return ResponseEntity.ok(response);
    }


    @PostMapping("/{hotelId}/room-types/{roomTypeId}/price")
    @Operation(
            summary = "Calculate hotel room price",
            description = """
                Calculates the complete room price for selected dates,
                including nightly rates and additional guest charges.
                """
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200",
                    description = "Price calculated successfully"),
            @ApiResponse(responseCode = "400",
                    description = "Invalid pricing request"),
            @ApiResponse(responseCode = "404",
                    description = "Hotel or room type not found")
    })
    public ResponseEntity<HotelPriceCalculationResponse> calculateHotelPrice(

            @PathVariable("hotelId")
            @Positive(message = "Hotel ID must be greater than zero")
            Long hotelId,

            @PathVariable("roomTypeId")
            @Positive(message = "Room type ID must be greater than zero")
            Long roomTypeId,

            @Valid @RequestBody HotelPriceCalculationRequest request
            ){

        HotelPriceCalculationResponse response = hotelPricingService.calculatePrice(
                hotelId, roomTypeId, request);

        return ResponseEntity.ok(response);



    }

    @Operation(
            summary = "Get hotel images",
            description = "Fetches all publicly available images of an active hotel ordered by display order."
    )
    @ApiResponse(responseCode = "200", description = "Successfully retrieved list of images")
    @ApiResponse(responseCode = "404", description = "Hotel is not found, inactive or unavailable")
    @GetMapping("/{hotelId}/images")
    public ResponseEntity<List<CustomerHotelImageResponse>> getHotelImages(
            @PathVariable("hotelId") @Positive Long hotelId
    ) {
        List<CustomerHotelImageResponse> response =
                customerHotelService.getHotelImages(hotelId);

        return ResponseEntity.ok(response);
    }

    @GetMapping("/{hotelId}")
    @Operation(
            summary = "Get hotel details",
            description = "Retrieves detailed information of a publicly available hotel"
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Hotel details retrieved successfully"),
            @ApiResponse(responseCode = "404", description = "Hotel not found")
    })
    public ResponseEntity<CustomerHotelDetailsResponse> getHotelDetails(
            @PathVariable("hotelId")
            @Positive(message = "Hotel ID must be greater than zero")
            Long hotelId
    ) {
        CustomerHotelDetailsResponse response =
                customerHotelService.getHotelDetails(hotelId);

        return ResponseEntity.ok(response);
    }
}
