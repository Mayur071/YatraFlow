
package com.yatraflow.customer.hotel.booking.service;

import com.yatraflow.admin.hotel.entity.HotelRoomType;
import com.yatraflow.admin.hotel.repository.HotelRoomTypeRepository;

import com.yatraflow.customer.hotel.booking.dto.request.CreateHotelBookingRequest;
import com.yatraflow.customer.hotel.booking.dto.request.HotelBookingSearchRequest;
import com.yatraflow.customer.hotel.booking.dto.response.HotelBookingResponse;
import com.yatraflow.customer.hotel.booking.entity.HotelBooking;
import com.yatraflow.customer.hotel.booking.enums.BookingStatus;
import com.yatraflow.customer.hotel.booking.enums.PaymentStatus;
import com.yatraflow.customer.hotel.booking.mapper.HotelBookingMapper;
import com.yatraflow.customer.hotel.booking.repository.HotelBookingRepository;
import com.yatraflow.customer.hotel.booking.repository.specification.HotelBookingSpecification;

import com.yatraflow.customer.hotel.dto.request.HotelPriceCalculationRequest;
import com.yatraflow.customer.hotel.dto.response.HotelPriceCalculationResponse;
import com.yatraflow.customer.hotel.service.HotelPricingService;

import com.yatraflow.exception.BusinessException;
import com.yatraflow.exception.ResourceNotFoundException;

import com.yatraflow.offer.coupon.service.CouponReservationService;
import com.yatraflow.offer.coupon.validation.CouponEligibilityContext;
import com.yatraflow.pricing.enums.PricingModule;
import com.yatraflow.user.entity.User;
import com.yatraflow.user.service.UserService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)

public class HotelBookingServiceImpl implements HotelBookingService {

    private final CouponReservationService couponReservationService;

    private static final int MAX_STAY_NIGHTS = 30;
    private static final int MAX_ROOMS_PER_BOOKING = 10;

    private static final String BOOKING_REFERENCE_PREFIX = "YF-HOTEL-";
    private static final String CURRENCY = "INR";

    private static final Set<String> ALLOWED_SORT_FIELDS = Set.of(
            "createdAt",
            "checkInDate",
            "checkOutDate",
            "totalAmount"
    );

    private final HotelBookingRepository bookingRepository;
    private final HotelRoomTypeRepository roomTypeRepository;

    private final HotelPricingService hotelPricingService;
    private final HotelInventoryReservationService inventoryReservationService;

    private final UserService userService;
    private final HotelBookingMapper hotelBookingMapper;

    @Value("${yatraflow.hotel.booking.hold-duration-minutes:10}")
    private long holdDurationMinutes;


    // =========================================================
    // CREATE BOOKING
    // =========================================================

    @Override
    @Transactional
    public HotelBookingResponse createBooking(
            Long hotelId,
            Long roomTypeId,
            CreateHotelBookingRequest request
    ) {

        validateBookingRequest(hotelId, roomTypeId, request);

        User user = getAuthenticatedUser();

        log.info(
                "Hotel booking initiated. userId={}, hotelId={}, roomTypeId={}, checkIn={}, checkOut={}, rooms={}",
                user.getId(),
                hotelId,
                roomTypeId,
                request.getCheckInDate(),
                request.getCheckOutDate(),
                request.getRooms()
        );

        HotelRoomType roomType = getActiveRoomType(
                hotelId,
                roomTypeId
        );

        long totalNights = calculateTotalNights(
                request.getCheckInDate(),
                request.getCheckOutDate()
        );

        /*
         * Calculate the latest price before reserving inventory.
         * The pricing service remains the source of truth for
         * room pricing, taxes, fees and coupon calculation.
         */
        HotelPriceCalculationResponse price =
                calculateFinalPrice(
                        hotelId,
                        roomTypeId,
                        request
                );

        validatePriceResponse(
                price,
                hotelId,
                roomTypeId,
                request,
                totalNights
        );

        /*
         * Revalidate and reserve inventory under database locks.
         * This must participate in the current booking transaction.
         */
        inventoryReservationService.reserveRooms(
                roomTypeId,
                request.getCheckInDate(),
                request.getCheckOutDate(),
                request.getRooms()
        );

        Instant now = Instant.now();

        HotelBooking booking = buildBooking(
                user,
                roomType,
                request,
                price,
                totalNights,
                now
        );

        HotelBooking savedBooking = bookingRepository.save(booking);

        String couponCode = savedBooking.getCouponCode();

        if (couponCode != null && !couponCode.isBlank()) {

            CouponEligibilityContext eligibilityContext =
                    new CouponEligibilityContext(
                            savedBooking.getRoomType().getId(),
                            savedBooking.getRoomType().getHotel().getId(),
                            savedBooking.getGrossAmount()
                    );

            couponReservationService.reserveCoupon(
                    couponCode,
                    PricingModule.HOTEL,
                    savedBooking.getBookingReference(),
                    eligibilityContext
            );

            log.info(
                    "Hotel coupon reservation completed. bookingReference={}, roomTypeId={}",
                    savedBooking.getBookingReference(),
                    savedBooking.getRoomType().getId()
            );
        }

        log.info(
                "Hotel booking created. bookingReference={}, userId={}, hotelId={}, roomTypeId={}, amount={}, currency={}",
                savedBooking.getBookingReference(),
                user.getId(),
                hotelId,
                roomTypeId,
                savedBooking.getTotalAmount(),
                savedBooking.getCurrency()
        );

        return hotelBookingMapper.toResponse(savedBooking);
    }


    // =========================================================
    // GET BOOKING DETAILS
    // =========================================================

    @Override
    public HotelBookingResponse getBookingDetails(
            String bookingReference
    ) {

        String normalizedReference =
                validateBookingReference(bookingReference);

        User user = getAuthenticatedUser();

        HotelBooking booking = bookingRepository
                .findByBookingReferenceAndUserId(
                        normalizedReference,
                        user.getId()
                )
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Booking not found."
                        )
                );

        log.debug(
                "Hotel booking details retrieved. bookingReference={}, userId={}",
                normalizedReference,
                user.getId()
        );

        return hotelBookingMapper.toResponse(booking);
    }


    // =========================================================
    // CUSTOMER BOOKING SEARCH
    // =========================================================

    @Override
    public Page<HotelBookingResponse> getMyBookings(
            HotelBookingSearchRequest request
    ) {

        User user = getAuthenticatedUser();

        validateSearchRequest(request);

        Sort.Direction direction = Sort.Direction.fromString(
                request.getDirection().trim().toUpperCase(Locale.ROOT)
        );

        Pageable pageable = PageRequest.of(
                request.getPage(),
                request.getSize(),
                Sort.by(direction, request.getSortBy())
        );

        log.debug(
                "Searching customer bookings. userId={}, reference={}, status={}, page={}, size={}",
                user.getId(),
                request.getBookingReference(),
                request.getStatus(),
                request.getPage(),
                request.getSize()
        );

        Page<HotelBooking> bookings = bookingRepository.findAll(
                HotelBookingSpecification.withFilters(
                        user.getId(),
                        request
                ),
                pageable
        );

        return bookings.map(hotelBookingMapper::toResponse);
    }


    // =========================================================
    // CANCEL PENDING BOOKING
    // =========================================================

    @Override
    @Transactional
    public HotelBookingResponse cancelBooking(
            String bookingReference
    ) {

        String normalizedReference =
                validateBookingReference(bookingReference);

        User user = getAuthenticatedUser();

        HotelBooking booking = getCustomerBooking(
                normalizedReference,
                user.getId()
        );

        /*
         * This version supports cancellation only for unpaid,
         * pending-payment bookings.
         *
         * Paid booking cancellation and refund will be handled
         * through the dedicated payment/refund workflow.
         */
        if (booking.getBookingStatus() != BookingStatus.PENDING_PAYMENT
                || booking.getPaymentStatus() != PaymentStatus.PENDING) {

            log.warn(
                    "Booking cancellation rejected due to invalid state. reference={}, status={}, paymentStatus={}",
                    normalizedReference,
                    booking.getBookingStatus(),
                    booking.getPaymentStatus()
            );

            throw new BusinessException(
                    "Only pending payment bookings can currently be cancelled."
            );
        }

        Instant now = Instant.now();

        if (booking.getHoldExpiresAt() == null
                || !booking.getHoldExpiresAt().isAfter(now)) {

            log.warn(
                    "Cancellation requested for expired booking hold. reference={}",
                    normalizedReference
            );

            throw new BusinessException(
                    "Booking reservation has expired."
            );
        }

        /*
         * Release reserved inventory and update booking state
         * in the same database transaction.
         */
        inventoryReservationService.releaseReservedRooms(
                booking.getRoomType().getId(),
                booking.getCheckInDate(),
                booking.getCheckOutDate(),
                booking.getRooms()
        );

        // Release coupon reservation if present.
        couponReservationService.releaseCoupon(
                PricingModule.HOTEL,
                booking.getBookingReference()
        );

        booking.setBookingStatus(BookingStatus.CANCELLED);
        booking.setCancelledAt(now);
        booking.setHoldExpiresAt(null);

        HotelBooking updatedBooking =
                bookingRepository.save(booking);

        log.info(
                "Pending hotel booking cancelled. reference={}, userId={}, roomsReleased={}",
                normalizedReference,
                user.getId(),
                booking.getRooms()
        );

        return hotelBookingMapper.toResponse(updatedBooking);
    }




    // =========================================================
    // PAYMENT CONFIRMATION
    // =========================================================

    @Override
    @Transactional
    public HotelBookingResponse confirmBooking(
            String bookingReference
    ) {

        log.warn(
                "Direct booking confirmation rejected. reference={}",
                bookingReference
        );

        throw new BusinessException(
                "Booking confirmation requires verified payment processing."
        );
    }


    // =========================================================
    // AUTHENTICATED CUSTOMER
    // =========================================================

    private User getAuthenticatedUser() {

        User user = userService.getCurrentUser();

        if (user == null || user.getId() == null) {
            log.warn("Hotel booking operation attempted without an authenticated customer.");

            throw new BusinessException(
                    "Authenticated customer could not be identified."
            );
        }

        return user;
    }


    // =========================================================
    // ROOM TYPE VALIDATION
    // =========================================================

    private HotelRoomType getActiveRoomType(
            Long hotelId,
            Long roomTypeId
    ) {

        HotelRoomType roomType = roomTypeRepository
                .findByIdAndHotelId(roomTypeId, hotelId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Room type not found for the specified hotel."
                        )
                );

        if (!Boolean.TRUE.equals(roomType.getActive())) {

            log.warn(
                    "Booking rejected for inactive room type. hotelId={}, roomTypeId={}",
                    hotelId,
                    roomTypeId
            );

            throw new BusinessException(
                    "This room type is currently unavailable."
            );
        }

        return roomType;
    }


    // =========================================================
    // PRICE CALCULATION
    // =========================================================

    private HotelPriceCalculationResponse calculateFinalPrice(
            Long hotelId,
            Long roomTypeId,
            CreateHotelBookingRequest request
    ) {

        HotelPriceCalculationRequest pricingRequest =
                new HotelPriceCalculationRequest();

        pricingRequest.setCheckInDate(request.getCheckInDate());
        pricingRequest.setCheckOutDate(request.getCheckOutDate());
        pricingRequest.setAdults(request.getAdults());
        pricingRequest.setChildren(request.getChildren());
        pricingRequest.setRooms(request.getRooms());

        pricingRequest.setCouponCode(
                normalizeCouponCode(request.getCouponCode())
        );

        log.debug(
                "Calculating current hotel booking price. hotelId={}, roomTypeId={}, couponPresent={}",
                hotelId,
                roomTypeId,
                request.getCouponCode() != null
                        && !request.getCouponCode().isBlank()
        );

        return hotelPricingService.calculatePrice(
                hotelId,
                roomTypeId,
                pricingRequest
        );
    }


    private void validatePriceResponse(
            HotelPriceCalculationResponse price,
            Long hotelId,
            Long roomTypeId,
            CreateHotelBookingRequest request,
            long expectedNights
    ) {

        if (price == null
                || !hotelId.equals(price.hotelId())
                || !roomTypeId.equals(price.roomTypeId())
                || !request.getCheckInDate().equals(price.checkInDate())
                || !request.getCheckOutDate().equals(price.checkOut())
                || !request.getAdults().equals(price.adults())
                || !request.getChildren().equals(price.children())
                || !request.getRooms().equals(price.rooms())
                || price.totalNights() == null
                || price.totalNights() != expectedNights
                || price.totalAmount() == null
                || price.grossAmount() == null
                || price.discountAmount() == null
                || price.taxableAmount() == null
                || price.taxAmount() == null
                || price.platformFeeAmount() == null
                || price.roomBasePrice() == null
                || price.extraAdultPrice() == null
                || price.extraChildCharges() == null
                || price.totalAmount().signum() < 0
                || price.grossAmount().signum() < 0
                || price.discountAmount().signum() < 0
                || price.taxableAmount().signum() < 0
                || price.taxAmount().signum() < 0
                || price.platformFeeAmount().signum() < 0
                || price.roomBasePrice().signum() < 0
                || price.extraAdultPrice().signum() < 0
                || price.extraChildCharges().signum() < 0) {

            log.error(
                    "Pricing response validation failed. hotelId={}, roomTypeId={}",
                    hotelId,
                    roomTypeId
            );

            throw new BusinessException(
                    "Unable to validate the final booking price."
            );
        }

        if (request.getCouponCode() != null
                && !request.getCouponCode().isBlank()
                && price.discountAmount().compareTo(BigDecimal.ZERO) <= 0) {

            throw new BusinessException(
                    "The applied coupon did not produce a valid discount."
            );
        }
    }


    // =========================================================
    // BUILD BOOKING ENTITY
    // =========================================================

    private HotelBooking buildBooking(
            User user,
            HotelRoomType roomType,
            CreateHotelBookingRequest request,
            HotelPriceCalculationResponse price,
            long totalNights,
            Instant now
    ) {

        return HotelBooking.builder()
                .bookingReference(generateBookingReference())
                .user(user)
                .roomType(roomType)

                .checkInDate(request.getCheckInDate())
                .checkOutDate(request.getCheckOutDate())
                .totalNights(Math.toIntExact(totalNights))

                .adults(request.getAdults())
                .children(request.getChildren())
                .rooms(request.getRooms())

                .roomBasePrice(price.roomBasePrice())
                .extraAdultPrice(price.extraAdultPrice())
                .extraChildCharges(price.extraChildCharges())

                .grossAmount(price.grossAmount())
                .discountAmount(price.discountAmount())
                .taxableAmount(price.taxableAmount())
                .taxAmount(price.taxAmount())
                .platformFeeAmount(price.platformFeeAmount())
                .totalAmount(price.totalAmount())

                .currency(CURRENCY)
                .couponCode(normalizeCouponCode(request.getCouponCode()))

                .bookingStatus(BookingStatus.PENDING_PAYMENT)
                .paymentStatus(PaymentStatus.PENDING)

                .holdExpiresAt(
                        now.plus(
                                holdDurationMinutes,
                                ChronoUnit.MINUTES
                        )
                )
                .build();
    }


    // =========================================================
    // BOOKING REQUEST VALIDATION
    // =========================================================

    private void validateBookingRequest(
            Long hotelId,
            Long roomTypeId,
            CreateHotelBookingRequest request
    ) {

        if (hotelId == null || hotelId <= 0
                || roomTypeId == null || roomTypeId <= 0) {

            throw new BusinessException(
                    "Valid hotel ID and room type ID are required."
            );
        }

        if (request == null) {
            throw new BusinessException(
                    "Booking request is required."
            );
        }

        LocalDate checkIn = request.getCheckInDate();
        LocalDate checkOut = request.getCheckOutDate();

        if (checkIn == null || checkOut == null) {
            throw new BusinessException(
                    "Check-in and check-out dates are required."
            );
        }

        if (!checkIn.isAfter(LocalDate.now())) {
            throw new BusinessException(
                    "Check-in date must be in the future."
            );
        }

        if (!checkOut.isAfter(checkIn)) {
            throw new BusinessException(
                    "Check-out date must be after check-in date."
            );
        }

        long nights = calculateTotalNights(checkIn, checkOut);

        if (nights > MAX_STAY_NIGHTS) {
            throw new BusinessException(
                    "Stay duration cannot exceed "
                            + MAX_STAY_NIGHTS + " nights."
            );
        }

        if (request.getAdults() == null
                || request.getAdults() < 1
                || request.getChildren() == null
                || request.getChildren() < 0
                || request.getRooms() == null
                || request.getRooms() < 1
                || request.getRooms() > MAX_ROOMS_PER_BOOKING) {

            throw new BusinessException(
                    "Invalid guest or room configuration."
            );
        }

        if (holdDurationMinutes <= 0) {
            throw new IllegalStateException(
                    "Hotel booking hold duration must be positive."
            );
        }
    }


    // =========================================================
    // SEARCH REQUEST VALIDATION
    // =========================================================

    private void validateSearchRequest(
            HotelBookingSearchRequest request
    ) {

        if (request == null) {
            throw new BusinessException(
                    "Booking search filters are required."
            );
        }

        if (request.getPage() == null || request.getPage() < 0
                || request.getSize() == null
                || request.getSize() < 1
                || request.getSize() > 50) {

            throw new BusinessException(
                    "Invalid pagination parameters."
            );
        }

        if (request.getSortBy() == null
                || !ALLOWED_SORT_FIELDS.contains(request.getSortBy())) {

            throw new BusinessException(
                    "Unsupported booking sort field."
            );
        }

        if (request.getDirection() == null
                || !(request.getDirection().equalsIgnoreCase("ASC")
                || request.getDirection().equalsIgnoreCase("DESC"))) {

            throw new BusinessException(
                    "Invalid sorting direction."
            );
        }

        if (request.getCheckInFrom() != null
                && request.getCheckInTo() != null
                && request.getCheckInFrom().isAfter(request.getCheckInTo())) {

            throw new BusinessException(
                    "Check-in start date cannot be after end date."
            );
        }

        if (request.getCheckOutFrom() != null
                && request.getCheckOutTo() != null
                && request.getCheckOutFrom().isAfter(request.getCheckOutTo())) {

            throw new BusinessException(
                    "Check-out start date cannot be after end date."
            );
        }

        if (request.getBookingReference() != null
                && request.getBookingReference().length() > 40) {

            throw new BusinessException(
                    "Booking reference cannot exceed 40 characters."
            );
        }
    }


    // =========================================================
    // CUSTOMER OWNERSHIP
    // =========================================================

    private HotelBooking getCustomerBooking(
            String bookingReference,
            Long userId
    ) {

        return bookingRepository
                .findByBookingReferenceAndUserId(
                        bookingReference,
                        userId
                )
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Booking not found."
                        )
                );
    }


    // =========================================================
    // BOOKING REFERENCE VALIDATION
    // =========================================================

    private String validateBookingReference(
            String bookingReference
    ) {

        if (bookingReference == null
                || bookingReference.isBlank()
                || bookingReference.length() > 40) {

            throw new BusinessException(
                    "Invalid booking reference."
            );
        }

        return bookingReference.trim();
    }


    // =========================================================
    // UTILITY METHODS
    // =========================================================

    private long calculateTotalNights(
            LocalDate checkInDate,
            LocalDate checkOutDate
    ) {

        return ChronoUnit.DAYS.between(
                checkInDate,
                checkOutDate
        );
    }


    private String generateBookingReference() {

        return BOOKING_REFERENCE_PREFIX
                + UUID.randomUUID()
                .toString()
                .replace("-", "")
                .substring(0, 20)
                .toUpperCase(Locale.ROOT);
    }


    private String normalizeCouponCode(String couponCode) {

        if (couponCode == null || couponCode.isBlank()) {
            return null;
        }

        return couponCode.trim().toUpperCase(Locale.ROOT);
    }
}
