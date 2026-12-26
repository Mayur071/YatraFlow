
package com.yatraflow.customer.hotel.booking.controller;

import com.yatraflow.customer.hotel.booking.dto.request.CreateHotelBookingRequest;
import com.yatraflow.customer.hotel.booking.dto.request.HotelBookingSearchRequest;
import com.yatraflow.customer.hotel.booking.dto.response.HotelBookingResponse;
import com.yatraflow.customer.hotel.booking.service.HotelBookingService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.net.URI;

@Slf4j
@Validated
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/customer/hotels")
@Tag(name = "Customer Hotel Bookings", description = "Hotel booking management APIs")
public class HotelBookingController {

    private final HotelBookingService hotelBookingService;

    // CREATE BOOKING

    @PostMapping("/{hotelId}/room-types/{roomTypeId}/bookings")
    @Operation(summary = "Create a hotel booking")
    public ResponseEntity<HotelBookingResponse> createBooking(

            @PathVariable
            @Positive Long hotelId,

            @PathVariable
            @Positive Long roomTypeId,

            @Valid @RequestBody
            CreateHotelBookingRequest request
    ) {

        HotelBookingResponse response =
                hotelBookingService.createBooking(
                        hotelId,
                        roomTypeId,
                        request
                );

        URI location = URI.create(
                "/api/v1/customer/hotels/bookings/"
                        + response.bookingReference()
        );

        log.info(
                "Customer booking endpoint completed. bookingReference={}",
                response.bookingReference()
        );

        return ResponseEntity.created(location).body(response);
    }

    // GET BOOKING DETAILS

    @GetMapping("/bookings/{bookingReference}")
    @Operation(summary = "Get booking details")
    public ResponseEntity<HotelBookingResponse> getBookingDetails(
            @PathVariable String bookingReference
    ) {

        return ResponseEntity.ok(
                hotelBookingService.getBookingDetails(bookingReference)
        );
    }

    // SEARCH AND FILTER CUSTOMER BOOKINGS

    @GetMapping("/bookings")
    @Operation(summary = "Search and filter customer bookings")
    public ResponseEntity<Page<HotelBookingResponse>> getMyBookings(

            @Valid @ModelAttribute
            HotelBookingSearchRequest request
    ) {

        Page<HotelBookingResponse> response =
                hotelBookingService.getMyBookings(request);

        return ResponseEntity.ok(response);
    }

    // CANCEL PENDING BOOKING

    @PatchMapping("/bookings/{bookingReference}/cancel")
    @Operation(summary = "Cancel a pending hotel booking")
    public ResponseEntity<HotelBookingResponse> cancelBooking(
            @PathVariable String bookingReference
    ) {

        HotelBookingResponse response =
                hotelBookingService.cancelBooking(bookingReference);

        log.info(
                "Customer cancellation endpoint completed. bookingReference={}",
                bookingReference
        );

        return ResponseEntity.ok(response);
    }
}
