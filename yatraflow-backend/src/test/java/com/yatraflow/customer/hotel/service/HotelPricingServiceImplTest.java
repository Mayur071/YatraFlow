
package com.yatraflow.customer.hotel.service;

import com.yatraflow.admin.hotel.entity.Hotel;
import com.yatraflow.admin.hotel.entity.HotelRoomInventory;
import com.yatraflow.admin.hotel.entity.HotelRoomType;
import com.yatraflow.admin.hotel.enums.HotelStatus;
import com.yatraflow.admin.hotel.enums.RoomTypeCategory;
import com.yatraflow.admin.hotel.repository.HotelRepository;
import com.yatraflow.admin.hotel.repository.HotelRoomInventoryRepository;
import com.yatraflow.admin.hotel.repository.HotelRoomTypeRepository;

import com.yatraflow.customer.hotel.dto.request.HotelPriceCalculationRequest;
import com.yatraflow.customer.hotel.dto.response.HotelPriceCalculationResponse;

import com.yatraflow.exception.BusinessException;
import com.yatraflow.exception.ResourceNotFoundException;

import com.yatraflow.pricing.dto.PricingCalculationRequest;
import com.yatraflow.pricing.dto.PricingCalculationResult;
import com.yatraflow.pricing.engine.PricingEngine;
import com.yatraflow.pricing.enums.PricingModule;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Currency;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class HotelPricingServiceImplTest {

    @Mock
    private HotelRepository hotelRepository;

    @Mock
    private HotelRoomTypeRepository roomTypeRepository;

    @Mock
    private HotelRoomInventoryRepository inventoryRepository;

    @Mock
    private PricingEngine pricingEngine;

    @InjectMocks
    private HotelPricingServiceImpl pricingService;

    private Hotel hotel;
    private HotelRoomType roomType;

    private static final Long HOTEL_ID = 1L;
    private static final Long ROOM_TYPE_ID = 10L;

    private LocalDate checkIn;
    private LocalDate checkOut;

    @BeforeEach
    void setUp() {

        checkIn = LocalDate.now().plusDays(2);
        checkOut = checkIn.plusDays(2);

        hotel = new Hotel();
        hotel.setId(HOTEL_ID);
        hotel.setName("Test Hotel");
        hotel.setActive(true);
        hotel.setStatus(HotelStatus.ACTIVE);

        roomType = new HotelRoomType();
        roomType.setId(ROOM_TYPE_ID);
        roomType.setName("Deluxe Room");
        roomType.setCategory(RoomTypeCategory.DELUXE);
        roomType.setActive(true);

        roomType.setMaxOccupancy(3);
        roomType.setMaxAdults(3);
        roomType.setMaxChildren(2);

        roomType.setIncludedAdults(2);
        roomType.setIncludedChildren(0);

        roomType.setBasePricePerNight(new BigDecimal("3000.00"));
        roomType.setExtraAdultPrice(new BigDecimal("800.00"));
        roomType.setExtraChildPrice(new BigDecimal("500.00"));
    }

    // =========================================================
    // PRICING ENGINE MOCK
    // =========================================================

    private void mockPricingEngine() {

        when(pricingEngine.calculate(
                any(PricingCalculationRequest.class)
        )).thenAnswer(invocation -> {

            PricingCalculationRequest request =
                    invocation.getArgument(0);

            BigDecimal amount = request.getBaseAmount();

            return new PricingCalculationResult(
                    request.getModule(),
                    request.getReferenceId(),
                    request.getCurrency(),
                    request.getCalculationDate(),
                    amount,
                    BigDecimal.ZERO,
                    amount,
                    BigDecimal.ZERO,
                    BigDecimal.ZERO,
                    amount,
                    List.of()
            );
        });
    }

    // =========================================================
    // SUCCESS SCENARIOS
    // =========================================================

    @Test
    void calculatePrice_shouldReturnCorrectPriceForMultipleNights() {

        HotelPriceCalculationRequest request = createRequest(2, 1);

        mockValidHotelAndRoomType();

        mockInventory(List.of(
                createInventory(checkIn, 10, 0, 0, 0, "3000.00"),
                createInventory(checkIn.plusDays(1), 10, 0, 0, 0, "3200.00")
        ));

        mockPricingEngine();

        HotelPriceCalculationResponse response =
                pricingService.calculatePrice(HOTEL_ID, ROOM_TYPE_ID, request);

        assertNotNull(response);

        assertEquals(HOTEL_ID, response.hotelId());
        assertEquals(ROOM_TYPE_ID, response.roomTypeId());

        assertEquals(checkIn, response.checkInDate());
        assertEquals(checkOut, response.checkOut());

        assertEquals(2, response.totalNights());

        assertEquals(new BigDecimal("6200.00"), response.roomBasePrice());
        assertEquals(new BigDecimal("0.00"), response.extraAdultPrice());
        assertEquals(new BigDecimal("1000.00"), response.extraChildCharges());

        assertEquals(new BigDecimal("7200.00"), response.grossAmount());
        assertEquals(new BigDecimal("7200.00"), response.totalAmount());

        assertEquals(2, response.nightlyBreakdown().size());

        assertEquals(
                new BigDecimal("3500.00"),
                response.nightlyBreakdown().get(0).totalPrice()
        );

        assertEquals(
                new BigDecimal("3700.00"),
                response.nightlyBreakdown().get(1).totalPrice()
        );

        verify(inventoryRepository)
                .findByRoomTypeIdAndInventoryDateBetweenOrderByInventoryDateAsc(
                        ROOM_TYPE_ID, checkIn, checkOut.minusDays(1)
                );

        verify(pricingEngine).calculate(any(PricingCalculationRequest.class));
    }

    @Test
    void calculatePrice_shouldApplyExtraAdultCharges() {

        HotelPriceCalculationRequest request = createRequest(3, 0);

        mockValidHotelAndRoomType();

        mockInventory(List.of(
                createInventory(checkIn, 10, 0, 0, 0, "3000.00"),
                createInventory(checkIn.plusDays(1), 10, 0, 0, 0, "3000.00")
        ));

        mockPricingEngine();

        HotelPriceCalculationResponse response =
                pricingService.calculatePrice(HOTEL_ID, ROOM_TYPE_ID, request);

        assertEquals(new BigDecimal("1600.00"), response.extraAdultPrice());
        assertEquals(new BigDecimal("7600.00"), response.grossAmount());
        assertEquals(new BigDecimal("7600.00"), response.totalAmount());

        verify(pricingEngine).calculate(any(PricingCalculationRequest.class));
    }

    @Test
    void calculatePrice_shouldNotApplyExtraGuestChargesWhenWithinIncludedOccupancy() {

        HotelPriceCalculationRequest request = createRequest(2, 0);

        mockValidHotelAndRoomType();

        mockInventory(List.of(
                createInventory(checkIn, 10, 0, 0, 0, "3000.00"),
                createInventory(checkIn.plusDays(1), 10, 0, 0, 0, "3000.00")
        ));

        mockPricingEngine();

        HotelPriceCalculationResponse response =
                pricingService.calculatePrice(HOTEL_ID, ROOM_TYPE_ID, request);

        assertEquals(new BigDecimal("0.00"), response.extraAdultPrice());
        assertEquals(new BigDecimal("0.00"), response.extraChildCharges());
        assertEquals(new BigDecimal("6000.00"), response.grossAmount());
        assertEquals(new BigDecimal("6000.00"), response.totalAmount());
    }

    @Test
    void calculatePrice_shouldReturnCorrectNightlyBreakdown() {

        HotelPriceCalculationRequest request = createRequest(2, 0);

        mockValidHotelAndRoomType();

        mockInventory(List.of(
                createInventory(checkIn, 10, 0, 0, 0, "2500.00"),
                createInventory(checkIn.plusDays(1), 10, 0, 0, 0, "3500.00")
        ));

        mockPricingEngine();

        HotelPriceCalculationResponse response =
                pricingService.calculatePrice(HOTEL_ID, ROOM_TYPE_ID, request);

        assertEquals(2, response.nightlyBreakdown().size());

        assertEquals(
                new BigDecimal("2500.00"),
                response.nightlyBreakdown().get(0).basePrice()
        );

        assertEquals(
                new BigDecimal("3500.00"),
                response.nightlyBreakdown().get(1).basePrice()
        );

        assertEquals(new BigDecimal("6000.00"), response.totalAmount());
    }

    @Test
    void calculatePrice_shouldMultiplyBasePriceBySelectedRoomCount() {

        HotelPriceCalculationRequest request = createRequest(2, 0);
        request.setRooms(2);

        mockValidHotelAndRoomType();

        mockInventory(List.of(
                createInventory(checkIn, 2, 0, 0, 0, "3000.00"),
                createInventory(checkIn.plusDays(1), 2, 0, 0, 0, "3000.00")
        ));

        mockPricingEngine();

        HotelPriceCalculationResponse response =
                pricingService.calculatePrice(HOTEL_ID, ROOM_TYPE_ID, request);

        assertEquals(new BigDecimal("12000.00"), response.roomBasePrice());
        assertEquals(new BigDecimal("0.00"), response.extraAdultPrice());
        assertEquals(new BigDecimal("0.00"), response.extraChildCharges());
        assertEquals(new BigDecimal("12000.00"), response.totalAmount());
    }

    @Test
    void calculatePrice_shouldSendCorrectRequestToPricingEngine() {

        HotelPriceCalculationRequest request = createRequest(2, 0);

        mockValidHotelAndRoomType();

        mockInventory(List.of(
                createInventory(checkIn, 10, 0, 0, 0, "3000.00"),
                createInventory(checkIn.plusDays(1), 10, 0, 0, 0, "3000.00")
        ));

        mockPricingEngine();

        pricingService.calculatePrice(HOTEL_ID, ROOM_TYPE_ID, request);

        verify(pricingEngine).calculate(argThat(pricingRequest ->
                pricingRequest.getModule() == PricingModule.HOTEL
                        && pricingRequest.getReferenceId().equals(ROOM_TYPE_ID)
                        && pricingRequest.getParentReferenceId().equals(HOTEL_ID)
                        && pricingRequest.getBaseAmount()
                        .compareTo(new BigDecimal("6000.00")) == 0
                        && pricingRequest.getCurrency().equals(
                        Currency.getInstance("INR"))
        ));
    }

    // =========================================================
    // INVENTORY VALIDATION
    // =========================================================

    @Test
    void calculatePrice_shouldThrowExceptionWhenInventoryIsMissing() {

        HotelPriceCalculationRequest request = createRequest(2, 0);

        mockValidHotelAndRoomType();
        mockInventory(List.of());

        assertThrows(
                BusinessException.class,
                () -> pricingService.calculatePrice(HOTEL_ID, ROOM_TYPE_ID, request)
        );

        verifyNoInteractions(pricingEngine);
    }

    @Test
    void calculatePrice_shouldThrowExceptionWhenRoomIsSoldOut() {

        HotelPriceCalculationRequest request = createRequest(2, 0);

        mockValidHotelAndRoomType();

        mockInventory(List.of(
                createInventory(checkIn, 5, 3, 1, 1, "3000.00"),
                createInventory(checkIn.plusDays(1), 10, 0, 0, 0, "3000.00")
        ));

        assertThrows(
                BusinessException.class,
                () -> pricingService.calculatePrice(HOTEL_ID, ROOM_TYPE_ID, request)
        );

        verifyNoInteractions(pricingEngine);
    }

    @Test
    void calculatePrice_shouldThrowExceptionWhenSelectedRoomsExceedAvailability() {

        HotelPriceCalculationRequest request = createRequest(2, 0);
        request.setRooms(2);

        mockValidHotelAndRoomType();

        mockInventory(List.of(
                createInventory(checkIn, 1, 0, 0, 0, "3000.00"),
                createInventory(checkIn.plusDays(1), 5, 0, 0, 0, "3000.00")
        ));

        assertThrows(
                BusinessException.class,
                () -> pricingService.calculatePrice(HOTEL_ID, ROOM_TYPE_ID, request)
        );

        verifyNoInteractions(pricingEngine);
    }

    @Test
    void calculatePrice_shouldThrowExceptionWhenInventoryPriceIsInvalid() {

        HotelPriceCalculationRequest request = createRequest(2, 0);

        mockValidHotelAndRoomType();

        mockInventory(List.of(
                createInventory(checkIn, 10, 0, 0, 0, null),
                createInventory(checkIn.plusDays(1), 10, 0, 0, 0, "3000.00")
        ));

        assertThrows(
                BusinessException.class,
                () -> pricingService.calculatePrice(HOTEL_ID, ROOM_TYPE_ID, request)
        );

        verifyNoInteractions(pricingEngine);
    }

    @Test
    void calculatePrice_shouldThrowExceptionWhenInventoryDateIsMissing() {

        HotelPriceCalculationRequest request = createRequest(2, 0);

        mockValidHotelAndRoomType();

        mockInventory(List.of(
                createInventory(checkIn, 10, 0, 0, 0, "3000.00")
        ));

        assertThrows(
                BusinessException.class,
                () -> pricingService.calculatePrice(HOTEL_ID, ROOM_TYPE_ID, request)
        );

        verifyNoInteractions(pricingEngine);
    }

    // =========================================================
    // HOTEL VALIDATION
    // =========================================================

    @Test
    void calculatePrice_shouldThrowExceptionWhenHotelIsInactive() {

        when(hotelRepository.findActiveCustomerHotelById(
                HOTEL_ID, HotelStatus.ACTIVE
        )).thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> pricingService.calculatePrice(
                        HOTEL_ID, ROOM_TYPE_ID, createRequest(2, 0)
                )
        );

        verifyNoInteractions(roomTypeRepository, inventoryRepository, pricingEngine);
    }

    @Test
    void calculatePrice_shouldThrowExceptionWhenHotelIsNotActiveStatus() {

        when(hotelRepository.findActiveCustomerHotelById(
                HOTEL_ID, HotelStatus.ACTIVE
        )).thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> pricingService.calculatePrice(
                        HOTEL_ID, ROOM_TYPE_ID, createRequest(2, 0)
                )
        );

        verifyNoInteractions(roomTypeRepository, inventoryRepository, pricingEngine);
    }

    @Test
    void calculatePrice_shouldThrowExceptionWhenHotelDoesNotExist() {

        when(hotelRepository.findActiveCustomerHotelById(
                HOTEL_ID, HotelStatus.ACTIVE
        )).thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> pricingService.calculatePrice(
                        HOTEL_ID, ROOM_TYPE_ID, createRequest(2, 0)
                )
        );

        verifyNoInteractions(roomTypeRepository, inventoryRepository, pricingEngine);
    }

    // =========================================================
    // ROOM TYPE VALIDATION
    // =========================================================

    @Test
    void calculatePrice_shouldThrowExceptionWhenRoomTypeIsInactive() {

        roomType.setActive(false);

        mockValidHotel();

        when(roomTypeRepository.findByIdAndHotelId(
                ROOM_TYPE_ID, HOTEL_ID
        )).thenReturn(Optional.of(roomType));

        assertThrows(
                BusinessException.class,
                () -> pricingService.calculatePrice(
                        HOTEL_ID, ROOM_TYPE_ID, createRequest(2, 0)
                )
        );

        verifyNoInteractions(inventoryRepository, pricingEngine);
    }

    @Test
    void calculatePrice_shouldThrowExceptionWhenRoomTypeDoesNotBelongToHotel() {

        mockValidHotel();

        when(roomTypeRepository.findByIdAndHotelId(
                ROOM_TYPE_ID, HOTEL_ID
        )).thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> pricingService.calculatePrice(
                        HOTEL_ID, ROOM_TYPE_ID, createRequest(2, 0)
                )
        );

        verifyNoInteractions(inventoryRepository, pricingEngine);
    }

    // =========================================================
    // OCCUPANCY VALIDATION
    // =========================================================

    @Test
    void calculatePrice_shouldThrowExceptionWhenAdultCountExceedsLimit() {

        HotelPriceCalculationRequest request = createRequest(4, 0);

        mockValidHotelAndRoomType();

        assertThrows(
                BusinessException.class,
                () -> pricingService.calculatePrice(HOTEL_ID, ROOM_TYPE_ID, request)
        );

        verifyNoInteractions(inventoryRepository, pricingEngine);
    }

    @Test
    void calculatePrice_shouldThrowExceptionWhenChildCountExceedsLimit() {

        HotelPriceCalculationRequest request = createRequest(2, 3);

        mockValidHotelAndRoomType();

        assertThrows(
                BusinessException.class,
                () -> pricingService.calculatePrice(HOTEL_ID, ROOM_TYPE_ID, request)
        );

        verifyNoInteractions(inventoryRepository, pricingEngine);
    }

    @Test
    void calculatePrice_shouldThrowExceptionWhenTotalOccupancyExceedsLimit() {

        HotelPriceCalculationRequest request = createRequest(3, 1);

        mockValidHotelAndRoomType();

        assertThrows(
                BusinessException.class,
                () -> pricingService.calculatePrice(HOTEL_ID, ROOM_TYPE_ID, request)
        );

        verifyNoInteractions(inventoryRepository, pricingEngine);
    }

    // =========================================================
    // REQUEST VALIDATION
    // =========================================================

    @Test
    void calculatePrice_shouldThrowExceptionWhenRequestIsNull() {

        assertThrows(
                BusinessException.class,
                () -> pricingService.calculatePrice(HOTEL_ID, ROOM_TYPE_ID, null)
        );

        verifyNoInteractions(
                hotelRepository, roomTypeRepository,
                inventoryRepository, pricingEngine
        );
    }

    @Test
    void calculatePrice_shouldThrowExceptionWhenCheckInDateIsToday() {

        HotelPriceCalculationRequest request = createRequest(2, 0);

        request.setCheckInDate(LocalDate.now());
        request.setCheckOutDate(LocalDate.now().plusDays(1));

        assertThrows(
                BusinessException.class,
                () -> pricingService.calculatePrice(HOTEL_ID, ROOM_TYPE_ID, request)
        );

        verifyNoInteractions(
                hotelRepository, roomTypeRepository,
                inventoryRepository, pricingEngine
        );
    }

    @Test
    void calculatePrice_shouldThrowExceptionWhenCheckOutIsBeforeCheckIn() {

        HotelPriceCalculationRequest request = createRequest(2, 0);
        request.setCheckOutDate(checkIn);

        assertThrows(
                BusinessException.class,
                () -> pricingService.calculatePrice(HOTEL_ID, ROOM_TYPE_ID, request)
        );

        verifyNoInteractions(
                hotelRepository, roomTypeRepository,
                inventoryRepository, pricingEngine
        );
    }

    @Test
    void calculatePrice_shouldThrowExceptionWhenStayExceedsMaximumNights() {

        HotelPriceCalculationRequest request = createRequest(2, 0);
        request.setCheckOutDate(checkIn.plusDays(31));

        assertThrows(
                BusinessException.class,
                () -> pricingService.calculatePrice(HOTEL_ID, ROOM_TYPE_ID, request)
        );

        verifyNoInteractions(
                hotelRepository, roomTypeRepository,
                inventoryRepository, pricingEngine
        );
    }

    @Test
    void calculatePrice_shouldThrowExceptionWhenRoomCountIsInvalid() {

        HotelPriceCalculationRequest request = createRequest(2, 0);
        request.setRooms(0);

        assertThrows(
                BusinessException.class,
                () -> pricingService.calculatePrice(HOTEL_ID, ROOM_TYPE_ID, request)
        );

        verifyNoInteractions(
                hotelRepository, roomTypeRepository,
                inventoryRepository, pricingEngine
        );
    }

    // =========================================================
    // TEST FIXTURES
    // =========================================================

    private HotelPriceCalculationRequest createRequest(
            int adults,
            int children
    ) {

        HotelPriceCalculationRequest request =
                new HotelPriceCalculationRequest();

        request.setCheckInDate(checkIn);
        request.setCheckOutDate(checkOut);
        request.setAdults(adults);
        request.setChildren(children);
        request.setRooms(1);

        return request;
    }

    private void mockValidHotel() {

        when(hotelRepository.findActiveCustomerHotelById(
                HOTEL_ID, HotelStatus.ACTIVE
        )).thenReturn(Optional.of(hotel));
    }

    private void mockValidHotelAndRoomType() {

        mockValidHotel();

        when(roomTypeRepository.findByIdAndHotelId(
                ROOM_TYPE_ID, HOTEL_ID
        )).thenReturn(Optional.of(roomType));
    }

    private void mockInventory(List<HotelRoomInventory> inventories) {

        when(inventoryRepository
                .findByRoomTypeIdAndInventoryDateBetweenOrderByInventoryDateAsc(
                        eq(ROOM_TYPE_ID),
                        eq(checkIn),
                        eq(checkOut.minusDays(1))
                ))
                .thenReturn(inventories);
    }

    private HotelRoomInventory createInventory(
            LocalDate date,
            int totalRooms,
            int bookedRooms,
            int reservedRooms,
            int blockedRooms,
            String price
    ) {

        HotelRoomInventory inventory = new HotelRoomInventory();

        inventory.setInventoryDate(date);
        inventory.setTotalRooms(totalRooms);
        inventory.setBookedRooms(bookedRooms);
        inventory.setReservedRooms(reservedRooms);
        inventory.setBlockedRooms(blockedRooms);

        inventory.setPricePerNight(
                price == null ? null : new BigDecimal(price)
        );

        return inventory;
    }
}
