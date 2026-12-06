
package com.yatraflow.customer.hotel.service;

import com.yatraflow.admin.hotel.entity.Hotel;
import com.yatraflow.admin.hotel.entity.HotelImage;
import com.yatraflow.admin.hotel.entity.HotelRoomInventory;
import com.yatraflow.admin.hotel.entity.HotelRoomType;
import com.yatraflow.admin.hotel.enums.HotelAmenity;
import com.yatraflow.admin.hotel.enums.HotelStatus;
import com.yatraflow.admin.hotel.repository.HotelImageRepository;
import com.yatraflow.admin.hotel.repository.HotelRepository;
import com.yatraflow.admin.hotel.repository.HotelRoomInventoryRepository;
import com.yatraflow.admin.hotel.repository.HotelRoomTypeRepository;
import com.yatraflow.admin.hotel.repository.projection.HotelAmenitySummary;
import com.yatraflow.admin.hotel.repository.projection.HotelImageSummary;
import com.yatraflow.customer.hotel.dto.request.CustomerHotelSearchRequest;
import com.yatraflow.customer.hotel.dto.request.CustomerRoomAvailabilityRequest;
import com.yatraflow.customer.hotel.dto.response.*;
import com.yatraflow.customer.hotel.specification.CustomerHotelSpecification;
import com.yatraflow.exception.BusinessException;
import com.yatraflow.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CustomerHotelServiceImpl implements CustomerHotelService {

    private static final int MAX_STAY_NIGHTS = 30;

    private final HotelRepository hotelRepository;
    private final HotelImageRepository hotelImageRepository;
    private final HotelRoomTypeRepository hotelRoomTypeRepository;
    private final HotelRoomInventoryRepository hotelRoomInventoryRepository;

    // =========================================================
    // HOTEL SEARCH / LISTING
    // =========================================================

    @Override
    public Page<CustomerHotelListResponse> searchHotels(
            CustomerHotelSearchRequest request,
            Pageable pageable
    ) {

        log.info("Customer hotel search initiated. Page: {}, Size: {}",
                pageable.getPageNumber(), pageable.getPageSize());

        Page<Hotel> hotelPage = hotelRepository.findAll(
                CustomerHotelSpecification.filterHotels(request),
                pageable
        );

        if (hotelPage.isEmpty()) {
            log.info("Customer hotel search completed. No hotels found.");

            return new PageImpl<>(
                    List.of(),
                    pageable,
                    hotelPage.getTotalElements()
            );
        }

        List<Hotel> hotels = hotelPage.getContent();

        List<Long> hotelIds = hotels.stream()
                .map(Hotel::getId)
                .toList();

        // Batch fetch featured images. Avoid N+1 queries.
        List<HotelImageSummary> images =
                hotelImageRepository.findImageSummariesByHotelIds(hotelIds);

        Map<Long, String> featuredImageMap = images.stream()
                .collect(Collectors.groupingBy(
                        HotelImageSummary::getHotelId,
                        Collectors.collectingAndThen(
                                Collectors.minBy(
                                        Comparator
                                                .comparing(
                                                        (HotelImageSummary image) ->
                                                                !Boolean.TRUE.equals(image.getFeatured())
                                                )
                                                .thenComparing(
                                                        HotelImageSummary::getDisplayOrder,
                                                        Comparator.nullsLast(Comparator.naturalOrder())
                                                )
                                ),
                                optional -> optional
                                        .map(HotelImageSummary::getImageUrl)
                                        .orElse(null)
                        )
                ));

        // Batch fetch amenities. Avoid lazy collection access.
        List<HotelAmenitySummary> amenities =
                hotelRepository.findAmenitiesByHotelIds(hotelIds);

        Map<Long, Set<HotelAmenity>> amenityMap =
                amenities.stream()
                        .collect(Collectors.groupingBy(
                                HotelAmenitySummary::getHotelId,
                                Collectors.mapping(
                                        HotelAmenitySummary::getAmenity,
                                        Collectors.toSet()
                                )
                        ));

        List<CustomerHotelListResponse> responses = hotels.stream()
                .map(hotel -> mapToListResponse(
                        hotel,
                        featuredImageMap.get(hotel.getId()),
                        amenityMap.getOrDefault(hotel.getId(), Set.of())
                ))
                .toList();

        log.info(
                "Customer hotel search completed. Results: {}, Total matching hotels: {}",
                responses.size(),
                hotelPage.getTotalElements()
        );

        return new PageImpl<>(
                responses,
                hotelPage.getPageable(),
                hotelPage.getTotalElements()
        );
    }

    // =========================================================
    // HOTEL DETAILS
    // =========================================================

    @Override
    public CustomerHotelDetailsResponse getHotelDetails(Long hotelId) {

        log.info("Fetching customer hotel details. Hotel ID: {}", hotelId);

        Hotel hotel = hotelRepository.findActiveCustomerHotelById(
                        hotelId,
                        HotelStatus.ACTIVE
                )
                .orElseThrow(() -> {
                    log.warn("Customer hotel details unavailable. Hotel ID: {}", hotelId);
                    return new ResourceNotFoundException(
                            "Hotel not found with id: " + hotelId
                    );
                });

        // Fetch hotel images in display order.
        List<HotelImage> hotelImages =
                hotelImageRepository.findByHotelIdOrderByDisplayOrderAsc(hotelId);

        List<CustomerHotelDetailsResponse.HotelImageDetails> images =
                hotelImages.stream()
                        .map(image ->
                                new CustomerHotelDetailsResponse.HotelImageDetails(
                                        image.getId(),
                                        image.getImageUrl(),
                                        image.getAltText(),
                                        image.getDisplayOrder(),
                                        image.getFeatured()
                                )
                        )
                        .toList();

        // Fetch amenities through the existing projection query.
        Set<HotelAmenity> amenities =
                hotelRepository.findAmenitiesByHotelIds(List.of(hotelId))
                        .stream()
                        .map(HotelAmenitySummary::getAmenity)
                        .collect(Collectors.toUnmodifiableSet());

        var location = hotel.getLocation();

        CustomerHotelDetailsResponse.LocationDetails locationDetails =
                new CustomerHotelDetailsResponse.LocationDetails(
                        location.getId(),
                        location.getName(),
                        location.getDisplayName(),
                        location.getState(),
                        location.getCountry(),
                        location.getCountryCode(),
                        location.getLatitude(),
                        location.getLongitude()
                );

        CustomerHotelDetailsResponse response =
                new CustomerHotelDetailsResponse(
                        hotel.getId(),
                        hotel.getSlug(),
                        hotel.getName(),
                        hotel.getDescription(),
                        hotel.getCategory(),
                        hotel.getStarRating(),
                        locationDetails,
                        hotel.getAddress(),
                        hotel.getPostalCode(),
                        hotel.getContactEmail(),
                        hotel.getContactPhone(),
                        hotel.getWebsiteUrl(),
                        hotel.getLatitude(),
                        hotel.getLongitude(),
                        hotel.getCheckInTime(),
                        hotel.getCheckOutTime(),
                        amenities,
                        images,
                        hotel.getFeatured()
                );

        log.info(
                "Customer hotel details retrieved successfully. Hotel ID: {}, Images: {}, Amenities: {}",
                hotelId,
                images.size(),
                amenities.size()
        );

        return response;
    }

    // =========================================================
    // HOTEL ROOM TYPES
    // =========================================================

    @Override
    public List<CustomerHotelRoomTypeResponse> getHotelRoomTypes(Long hotelId) {

        log.info("Fetching customer room types. Hotel ID: {}", hotelId);

        Hotel hotel = hotelRepository.findActiveCustomerHotelById(
                        hotelId,
                        HotelStatus.ACTIVE
                )
                .orElseThrow(() -> {
                    log.warn("Cannot fetch room types. Hotel unavailable. Hotel ID: {}", hotelId);
                    return new ResourceNotFoundException(
                            "Hotel not found with id: " + hotelId
                    );
                });

        List<HotelRoomType> roomTypes =
                hotelRoomTypeRepository.findByHotelIdAndActiveTrue(hotel.getId());

        List<CustomerHotelRoomTypeResponse> responses = roomTypes.stream()
                .map(this::mapToRoomTypeResponse)
                .toList();

        log.info(
                "Customer room types retrieved. Hotel ID: {}, Room types: {}",
                hotelId,
                responses.size()
        );

        return responses;
    }

    // =========================================================
    // ROOM AVAILABILITY
    // =========================================================

    @Override
    public CustomerRoomAvailabilityResponse checkRoomAvailability(
            Long hotelId,
            Long roomTypeId,
            CustomerRoomAvailabilityRequest request
    ) {

        log.info(
                "Room availability check initiated. Hotel ID: {}, Room Type ID: {}",
                hotelId,
                roomTypeId
        );

        if (request == null) {
            throw new BusinessException("Availability request is required.");
        }

        LocalDate checkIn = request.checkInDate();
        LocalDate checkOut = request.checkOutDate();

        if (checkIn == null || checkOut == null) {
            throw new BusinessException(
                    "Check-in and check-out dates are required."
            );
        }

        if (checkIn.isBefore(LocalDate.now())) {
            throw new BusinessException(
                    "Check-in date cannot be in the past."
            );
        }

        if (!checkOut.isAfter(checkIn)) {
            throw new BusinessException(
                    "Check-out date must be after check-in date."
            );
        }

        long totalNights = ChronoUnit.DAYS.between(checkIn, checkOut);

        if (totalNights > MAX_STAY_NIGHTS) {
            throw new BusinessException(
                    "Stay duration cannot exceed 30 nights."
            );
        }

        Hotel hotel = hotelRepository.findActiveCustomerHotelById(
                        hotelId,
                        HotelStatus.ACTIVE
                )
                .orElseThrow(() -> {
                    log.warn("Availability check failed. Hotel unavailable. Hotel ID: {}", hotelId);
                    return new ResourceNotFoundException(
                            "Hotel not found with id: " + hotelId
                    );
                });

        HotelRoomType roomType = hotelRoomTypeRepository
                .findByIdAndHotelId(roomTypeId, hotel.getId())
                .filter(type -> Boolean.TRUE.equals(type.getActive()))
                .orElseThrow(() -> {
                    log.warn(
                            "Availability check failed. Active room type not found. Hotel ID: {}, Room Type ID: {}",
                            hotelId,
                            roomTypeId
                    );
                    return new ResourceNotFoundException(
                            "Active room type not found with id: " + roomTypeId
                    );
                });

        int adults = request.adults();
        int children = request.children();
        int roomsRequired = request.roomsRequired();

        if (adults < 1 || children < 0 || roomsRequired < 1) {
            throw new BusinessException(
                    "Invalid guest or room configuration."
            );
        }

        if (roomType.getMaxAdults() == null
                || roomType.getMaxChildren() == null
                || roomType.getMaxOccupancy() == null) {
            log.error(
                    "Room capacity configuration is incomplete. Room Type ID: {}",
                    roomTypeId
            );
            throw new BusinessException(
                    "Room capacity configuration is unavailable."
            );
        }

        if (adults > roomType.getMaxAdults() * roomsRequired) {
            throw new BusinessException(
                    "Adult count exceeds the room capacity."
            );
        }

        if (children > roomType.getMaxChildren() * roomsRequired) {
            throw new BusinessException(
                    "Child count exceeds the room capacity."
            );
        }

        if (adults + children > roomType.getMaxOccupancy() * roomsRequired) {
            throw new BusinessException(
                    "Total guest count exceeds the room capacity."
            );
        }

        // Checkout date is excluded from inventory calculation.
        LocalDate lastOccupiedNight = checkOut.minusDays(1);

        List<HotelRoomInventory> inventories =
                hotelRoomInventoryRepository
                        .findByRoomTypeIdAndInventoryDateBetweenOrderByInventoryDateAsc(
                                roomTypeId,
                                checkIn,
                                lastOccupiedNight
                        );

        Map<LocalDate, HotelRoomInventory> inventoryByDate = new HashMap<>();

        for (HotelRoomInventory inventory : inventories) {
            inventoryByDate.put(
                    inventory.getInventoryDate(),
                    inventory
            );
        }

        List<CustomerRoomAvailabilityResponse.DailyAvailability>
                dailyAvailability = new ArrayList<>();

        int minimumAvailableRooms = Integer.MAX_VALUE;
        boolean overallAvailable = true;

        for (LocalDate date = checkIn;
             date.isBefore(checkOut);
             date = date.plusDays(1)) {

            HotelRoomInventory inventory = inventoryByDate.get(date);

            // Missing inventory is treated as unavailable.
            int availableRooms = inventory == null
                    ? 0
                    : Math.max(0, inventory.getAvailableRooms());

            boolean dateAvailable = inventory != null
                    && availableRooms >= roomsRequired;

            if (!dateAvailable) {
                overallAvailable = false;
            }

            minimumAvailableRooms = Math.min(
                    minimumAvailableRooms,
                    availableRooms
            );

            dailyAvailability.add(
                    new CustomerRoomAvailabilityResponse.DailyAvailability(
                            date,
                            availableRooms,
                            dateAvailable
                    )
            );
        }

        CustomerRoomAvailabilityResponse response =
                new CustomerRoomAvailabilityResponse(
                        hotel.getId(),
                        roomType.getId(),
                        checkIn,
                        checkOut,
                        roomsRequired,
                        overallAvailable,
                        minimumAvailableRooms,
                        dailyAvailability
                );

        log.info(
                "Room availability check completed. Hotel ID: {}, Room Type ID: {}, Available: {}, Minimum Rooms: {}",
                hotelId,
                roomTypeId,
                overallAvailable,
                minimumAvailableRooms
        );

        return response;
    }

    // =========================================================
    // HOTEL IMAGE GALLERY
    // =========================================================

    @Override
    public List<CustomerHotelImageResponse> getHotelImages(Long hotelId) {

        log.info("Fetching customer hotel images. Hotel ID: {}", hotelId);

        hotelRepository.findActiveCustomerHotelById(
                        hotelId,
                        HotelStatus.ACTIVE
                )
                .orElseThrow(() -> {
                    log.warn("Cannot fetch hotel images. Hotel unavailable. Hotel ID: {}", hotelId);
                    return new ResourceNotFoundException(
                            "Hotel not found or unavailable with id: " + hotelId
                    );
                });

        List<HotelImage> hotelImages =
                hotelImageRepository.findByHotelIdOrderByDisplayOrderAsc(hotelId);

        List<CustomerHotelImageResponse> responses = hotelImages.stream()
                .map(this::mapToHotelImageResponse)
                .toList();

        log.info(
                "Customer hotel images retrieved. Hotel ID: {}, Image count: {}",
                hotelId,
                responses.size()
        );

        return responses;
    }

    // =========================================================
    // PRIVATE MAPPERS
    // =========================================================

    private CustomerHotelImageResponse mapToHotelImageResponse(
            HotelImage hotelImage
    ) {

        return new CustomerHotelImageResponse(
                hotelImage.getId(),
                hotelImage.getImageUrl(),
                hotelImage.getAltText(),
                hotelImage.getDisplayOrder(),
                hotelImage.getFeatured()
        );
    }

    private CustomerHotelListResponse mapToListResponse(
            Hotel hotel,
            String featuredImageUrl,
            Set<HotelAmenity> amenities
    ) {

        return new CustomerHotelListResponse(
                hotel.getId(),
                hotel.getSlug(),
                hotel.getName(),
                hotel.getCategory(),
                hotel.getStarRating(),
                hotel.getLocation().getDisplayName(),
                hotel.getLocation().getState(),
                hotel.getLocation().getCountry(),
                hotel.getAddress(),
                featuredImageUrl,
                amenities,
                hotel.getFeatured()
        );
    }

    private CustomerHotelRoomTypeResponse mapToRoomTypeResponse(
            HotelRoomType roomType
    ) {

        return new CustomerHotelRoomTypeResponse(
                roomType.getId(),
                roomType.getName(),
                roomType.getDescription(),
                roomType.getCategory(),
                roomType.getMaxOccupancy(),
                roomType.getMaxAdults(),
                roomType.getMaxChildren(),
                roomType.getIncludedAdults(),
                roomType.getIncludedChildren(),
                roomType.getBedCount(),
                roomType.getBedDescription(),
                roomType.getBreakfastIncluded(),
                roomType.getRefundable()
        );
    }
}
