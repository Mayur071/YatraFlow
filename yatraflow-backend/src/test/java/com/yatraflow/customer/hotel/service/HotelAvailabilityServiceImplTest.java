
package com.yatraflow.customer.hotel.service;

import com.yatraflow.admin.hotel.entity.Hotel;
import com.yatraflow.admin.hotel.entity.HotelRoomInventory;
import com.yatraflow.admin.hotel.entity.HotelRoomType;
import com.yatraflow.admin.hotel.enums.HotelStatus;
import com.yatraflow.admin.hotel.repository.HotelRepository;
import com.yatraflow.admin.hotel.repository.HotelRoomInventoryRepository;
import com.yatraflow.admin.hotel.repository.HotelRoomTypeRepository;
import com.yatraflow.customer.hotel.dto.request.HotelAvailabilityRequest;
import com.yatraflow.customer.hotel.dto.response.HotelAvailabilityResponse;
import com.yatraflow.exception.BusinessException;
import com.yatraflow.exception.ResourceNotFoundException;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class HotelAvailabilityServiceImplTest {

    @Mock
    private HotelRepository hotelRepository;

    @Mock
    private HotelRoomTypeRepository roomTypeRepository;

    @Mock
    private HotelRoomInventoryRepository inventoryRepository;

    @InjectMocks
    private HotelAvailabilityServiceImpl availabilityService;

    private static final Long HOTEL_ID = 1L;
    private static final Long ROOM_TYPE_ID = 10L;

    private Hotel hotel;
    private HotelRoomType roomType;
    private HotelAvailabilityRequest request;

    private LocalDate checkInDate;
    private LocalDate checkOutDate;

    @BeforeEach
    void setUp() {

        checkInDate = LocalDate.now().plusDays(2);
        checkOutDate = checkInDate.plusDays(3);

        hotel = Hotel.builder()
                .id(HOTEL_ID)
                .name("Test Hotel")
                .active(true)
                .status(HotelStatus.ACTIVE)
                .build();

        roomType = HotelRoomType.builder()
                .id(ROOM_TYPE_ID)
                .name("Deluxe Room")
                .active(true)
                .maxOccupancy(3)
                .maxAdults(2)
                .maxChildren(1)
                .includedAdults(2)
                .includedChildren(0)
                .build();

        request = createRequest(
                checkInDate,
                checkOutDate,
                2,
                1,
                1
        );
    }

    // ---------------------------------------------------------
    // SUCCESSFUL AVAILABILITY SCENARIOS
    // ---------------------------------------------------------

    @Test
    void checkAvailability_shouldReturnAvailable_whenAllNightsHaveSufficientRooms() {

        mockValidHotelAndRoomType();

        when(inventoryRepository
                .findByRoomTypeIdAndInventoryDateBetweenOrderByInventoryDateAsc(
                        ROOM_TYPE_ID,
                        checkInDate,
                        checkOutDate.minusDays(1)
                ))
                .thenReturn(List.of(
                        createInventory(checkInDate, 10, 2, 1, 1),
                        createInventory(checkInDate.plusDays(1), 10, 3, 1, 1),
                        createInventory(checkInDate.plusDays(2), 10, 4, 1, 1)
                ));

        HotelAvailabilityResponse response =
                availabilityService.checkAvailability(
                        HOTEL_ID,
                        ROOM_TYPE_ID,
                        request
                );

        assertNotNull(response);
        assertEquals(HOTEL_ID, response.hotelId());
        assertEquals(ROOM_TYPE_ID, response.roomTypeId());

        assertEquals(checkInDate, response.checkInDate());
        assertEquals(checkOutDate, response.checkOutDate());

        assertEquals(3, response.totalNights());
        assertEquals(2, response.adults());
        assertEquals(1, response.children());
        assertEquals(1, response.requestedRooms());

        assertEquals(4, response.minimumAvailableRooms());
        assertTrue(response.available());

        assertEquals(3, response.nightlyAvailability().size());

        verify(inventoryRepository)
                .findByRoomTypeIdAndInventoryDateBetweenOrderByInventoryDateAsc(
                        ROOM_TYPE_ID,
                        checkInDate,
                        checkOutDate.minusDays(1)
                );
    }

    @Test
    void checkAvailability_shouldReturnCorrectNightlyAvailability() {

        mockValidHotelAndRoomType();

        when(inventoryRepository
                .findByRoomTypeIdAndInventoryDateBetweenOrderByInventoryDateAsc(
                        anyLong(),
                        any(),
                        any()
                ))
                .thenReturn(List.of(
                        createInventory(checkInDate, 10, 2, 1, 1),
                        createInventory(checkInDate.plusDays(1), 10, 5, 1, 1),
                        createInventory(checkInDate.plusDays(2), 10, 3, 1, 1)
                ));

        HotelAvailabilityResponse response =
                availabilityService.checkAvailability(
                        HOTEL_ID,
                        ROOM_TYPE_ID,
                        request
                );

        assertEquals(6,
                response.nightlyAvailability().get(0).availableRooms());

        assertEquals(3,
                response.nightlyAvailability().get(1).availableRooms());

        assertEquals(5,
                response.nightlyAvailability().get(2).availableRooms());
    }

    @Test
    void checkAvailability_shouldReturnMinimumAvailableRoomsAcrossEntireStay() {

        mockValidHotelAndRoomType();

        when(inventoryRepository
                .findByRoomTypeIdAndInventoryDateBetweenOrderByInventoryDateAsc(
                        anyLong(),
                        any(),
                        any()
                ))
                .thenReturn(List.of(
                        createInventory(checkInDate, 10, 2, 1, 1),
                        createInventory(checkInDate.plusDays(1), 10, 7, 1, 1),
                        createInventory(checkInDate.plusDays(2), 10, 4, 1, 1)
                ));

        HotelAvailabilityResponse response =
                availabilityService.checkAvailability(
                        HOTEL_ID,
                        ROOM_TYPE_ID,
                        request
                );

        assertEquals(1, response.minimumAvailableRooms());
    }

    @Test
    void checkAvailability_shouldReturnAvailable_whenRequestedRoomsExactlyMatchAvailableRooms() {

        mockValidHotelAndRoomType();

        request.setRooms(2);

        when(inventoryRepository
                .findByRoomTypeIdAndInventoryDateBetweenOrderByInventoryDateAsc(
                        anyLong(),
                        any(),
                        any()
                ))
                .thenReturn(List.of(
                        createInventory(checkInDate, 5, 2, 1, 0),
                        createInventory(checkInDate.plusDays(1), 5, 2, 1, 0),
                        createInventory(checkInDate.plusDays(2), 5, 2, 1, 0)
                ));

        HotelAvailabilityResponse response =
                availabilityService.checkAvailability(
                        HOTEL_ID,
                        ROOM_TYPE_ID,
                        request
                );

        assertTrue(response.available());
        assertEquals(2, response.minimumAvailableRooms());
    }

    // ---------------------------------------------------------
    // SOLD OUT / INSUFFICIENT AVAILABILITY
    // ---------------------------------------------------------

    @Test
    void checkAvailability_shouldReturnUnavailable_whenOneNightIsSoldOut() {

        mockValidHotelAndRoomType();

        when(inventoryRepository
                .findByRoomTypeIdAndInventoryDateBetweenOrderByInventoryDateAsc(
                        anyLong(),
                        any(),
                        any()
                ))
                .thenReturn(List.of(
                        createInventory(checkInDate, 10, 5, 1, 1),
                        createInventory(checkInDate.plusDays(1), 10, 8, 1, 1),
                        createInventory(checkInDate.plusDays(2), 10, 4, 1, 1)
                ));

        HotelAvailabilityResponse response =
                availabilityService.checkAvailability(
                        HOTEL_ID,
                        ROOM_TYPE_ID,
                        request
                );

        assertFalse(response.available());

        assertFalse(
                response.nightlyAvailability().get(1).available()
        );

        assertEquals(
                0,
                response.nightlyAvailability().get(1).availableRooms()
        );
    }

    @Test
    void checkAvailability_shouldReturnUnavailable_whenAvailableRoomsAreLessThanRequestedRooms() {

        mockValidHotelAndRoomType();

        request.setRooms(3);

        when(inventoryRepository
                .findByRoomTypeIdAndInventoryDateBetweenOrderByInventoryDateAsc(
                        anyLong(),
                        any(),
                        any()
                ))
                .thenReturn(List.of(
                        createInventory(checkInDate, 10, 8, 0, 0),
                        createInventory(checkInDate.plusDays(1), 10, 7, 0, 0),
                        createInventory(checkInDate.plusDays(2), 10, 6, 0, 0)
                ));

        HotelAvailabilityResponse response =
                availabilityService.checkAvailability(
                        HOTEL_ID,
                        ROOM_TYPE_ID,
                        request
                );

        assertFalse(response.available());
        assertEquals(2, response.minimumAvailableRooms());
    }

    // ---------------------------------------------------------
    // HOTEL VALIDATION
    // ---------------------------------------------------------

    @Test
    void checkAvailability_shouldThrowException_whenHotelDoesNotExist() {

        when(hotelRepository.findById(HOTEL_ID))
                .thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> availabilityService.checkAvailability(
                        HOTEL_ID,
                        ROOM_TYPE_ID,
                        request
                )
        );

        verifyNoInteractions(roomTypeRepository, inventoryRepository);
    }

    @Test
    void checkAvailability_shouldThrowException_whenHotelIsInactive() {

        hotel.setActive(false);

        when(hotelRepository.findById(HOTEL_ID))
                .thenReturn(Optional.of(hotel));

        assertThrows(
                BusinessException.class,
                () -> availabilityService.checkAvailability(
                        HOTEL_ID,
                        ROOM_TYPE_ID,
                        request
                )
        );

        verifyNoInteractions(roomTypeRepository, inventoryRepository);
    }

    @Test
    void checkAvailability_shouldThrowException_whenHotelStatusIsNotActive() {

        hotel.setStatus(HotelStatus.SUSPENDED);

        when(hotelRepository.findById(HOTEL_ID))
                .thenReturn(Optional.of(hotel));

        assertThrows(
                BusinessException.class,
                () -> availabilityService.checkAvailability(
                        HOTEL_ID,
                        ROOM_TYPE_ID,
                        request
                )
        );

        verifyNoInteractions(roomTypeRepository, inventoryRepository);
    }

    // ---------------------------------------------------------
    // ROOM TYPE VALIDATION
    // ---------------------------------------------------------

    @Test
    void checkAvailability_shouldThrowException_whenRoomTypeDoesNotExistForHotel() {

        when(hotelRepository.findById(HOTEL_ID))
                .thenReturn(Optional.of(hotel));

        when(roomTypeRepository.findByIdAndHotelId(
                ROOM_TYPE_ID,
                HOTEL_ID
        )).thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> availabilityService.checkAvailability(
                        HOTEL_ID,
                        ROOM_TYPE_ID,
                        request
                )
        );

        verifyNoInteractions(inventoryRepository);
    }

    @Test
    void checkAvailability_shouldThrowException_whenRoomTypeIsInactive() {

        roomType.setActive(false);

        mockValidHotel();

        when(roomTypeRepository.findByIdAndHotelId(
                ROOM_TYPE_ID,
                HOTEL_ID
        )).thenReturn(Optional.of(roomType));

        assertThrows(
                BusinessException.class,
                () -> availabilityService.checkAvailability(
                        HOTEL_ID,
                        ROOM_TYPE_ID,
                        request
                )
        );

        verifyNoInteractions(inventoryRepository);
    }

    // ---------------------------------------------------------
    // OCCUPANCY VALIDATION
    // ---------------------------------------------------------

    @Test
    void checkAvailability_shouldThrowException_whenAdultCountExceedsCapacity() {

        request.setAdults(3);

        mockValidHotelAndRoomType();

        assertThrows(
                BusinessException.class,
                () -> availabilityService.checkAvailability(
                        HOTEL_ID,
                        ROOM_TYPE_ID,
                        request
                )
        );

        verifyNoInteractions(inventoryRepository);
    }

    @Test
    void checkAvailability_shouldThrowException_whenChildrenCountExceedsCapacity() {

        request.setChildren(2);

        mockValidHotelAndRoomType();

        assertThrows(
                BusinessException.class,
                () -> availabilityService.checkAvailability(
                        HOTEL_ID,
                        ROOM_TYPE_ID,
                        request
                )
        );

        verifyNoInteractions(inventoryRepository);
    }

    @Test
    void checkAvailability_shouldThrowException_whenTotalGuestCountExceedsCapacity() {

        request.setAdults(2);
        request.setChildren(2);

        mockValidHotelAndRoomType();

        assertThrows(
                BusinessException.class,
                () -> availabilityService.checkAvailability(
                        HOTEL_ID,
                        ROOM_TYPE_ID,
                        request
                )
        );

        verifyNoInteractions(inventoryRepository);
    }

    @Test
    void checkAvailability_shouldThrowException_whenRoomConfigurationIsInvalid() {

        roomType.setMaxOccupancy(0);

        mockValidHotelAndRoomType();

        assertThrows(
                BusinessException.class,
                () -> availabilityService.checkAvailability(
                        HOTEL_ID,
                        ROOM_TYPE_ID,
                        request
                )
        );

        verifyNoInteractions(inventoryRepository);
    }

    // ---------------------------------------------------------
    // INVENTORY VALIDATION
    // ---------------------------------------------------------

    @Test
    void checkAvailability_shouldThrowException_whenInventoryIsMissing() {

        mockValidHotelAndRoomType();

        when(inventoryRepository
                .findByRoomTypeIdAndInventoryDateBetweenOrderByInventoryDateAsc(
                        anyLong(),
                        any(),
                        any()
                ))
                .thenReturn(List.of(
                        createInventory(checkInDate, 10, 2, 1, 1),
                        createInventory(checkInDate.plusDays(2), 10, 2, 1, 1)
                ));

        assertThrows(
                BusinessException.class,
                () -> availabilityService.checkAvailability(
                        HOTEL_ID,
                        ROOM_TYPE_ID,
                        request
                )
        );
    }

    @Test
    void checkAvailability_shouldThrowException_whenInventoryHasNullDate() {

        mockValidHotelAndRoomType();

        HotelRoomInventory invalidInventory =
                createInventory(checkInDate, 10, 2, 1, 1);

        invalidInventory.setInventoryDate(null);

        when(inventoryRepository
                .findByRoomTypeIdAndInventoryDateBetweenOrderByInventoryDateAsc(
                        anyLong(),
                        any(),
                        any()
                ))
                .thenReturn(List.of(invalidInventory));

        assertThrows(
                BusinessException.class,
                () -> availabilityService.checkAvailability(
                        HOTEL_ID,
                        ROOM_TYPE_ID,
                        request
                )
        );
    }

    @Test
    void checkAvailability_shouldThrowException_whenInventoryValuesAreInvalid() {

        mockValidHotelAndRoomType();

        HotelRoomInventory invalidInventory =
                createInventory(checkInDate, 10, 2, 1, 1);

        invalidInventory.setTotalRooms(null);

        when(inventoryRepository
                .findByRoomTypeIdAndInventoryDateBetweenOrderByInventoryDateAsc(
                        anyLong(),
                        any(),
                        any()
                ))
                .thenReturn(List.of(
                        invalidInventory,
                        createInventory(checkInDate.plusDays(1), 10, 2, 1, 1),
                        createInventory(checkInDate.plusDays(2), 10, 2, 1, 1)
                ));

        assertThrows(
                BusinessException.class,
                () -> availabilityService.checkAvailability(
                        HOTEL_ID,
                        ROOM_TYPE_ID,
                        request
                )
        );
    }

    @Test
    void checkAvailability_shouldThrowException_whenOccupiedRoomsExceedTotalRooms() {

        mockValidHotelAndRoomType();

        when(inventoryRepository
                .findByRoomTypeIdAndInventoryDateBetweenOrderByInventoryDateAsc(
                        anyLong(),
                        any(),
                        any()
                ))
                .thenReturn(List.of(
                        createInventory(checkInDate, 5, 3, 2, 1),
                        createInventory(checkInDate.plusDays(1), 10, 2, 1, 1),
                        createInventory(checkInDate.plusDays(2), 10, 2, 1, 1)
                ));

        assertThrows(
                BusinessException.class,
                () -> availabilityService.checkAvailability(
                        HOTEL_ID,
                        ROOM_TYPE_ID,
                        request
                )
        );
    }

    @Test
    void checkAvailability_shouldThrowException_whenDuplicateInventoryDatesExist() {

        mockValidHotelAndRoomType();

        when(inventoryRepository
                .findByRoomTypeIdAndInventoryDateBetweenOrderByInventoryDateAsc(
                        anyLong(),
                        any(),
                        any()
                ))
                .thenReturn(List.of(
                        createInventory(checkInDate, 10, 2, 1, 1),
                        createInventory(checkInDate, 10, 3, 1, 1),
                        createInventory(checkInDate.plusDays(1), 10, 2, 1, 1),
                        createInventory(checkInDate.plusDays(2), 10, 2, 1, 1)
                ));

        assertThrows(
                BusinessException.class,
                () -> availabilityService.checkAvailability(
                        HOTEL_ID,
                        ROOM_TYPE_ID,
                        request
                )
        );
    }

    // ---------------------------------------------------------
    // REQUEST VALIDATION
    // ---------------------------------------------------------

    @Test
    void checkAvailability_shouldThrowException_whenRequestIsNull() {

        assertThrows(
                BusinessException.class,
                () -> availabilityService.checkAvailability(
                        HOTEL_ID,
                        ROOM_TYPE_ID,
                        null
                )
        );

        verifyNoInteractions(hotelRepository, roomTypeRepository, inventoryRepository);
    }

    @Test
    void checkAvailability_shouldThrowException_whenHotelIdIsInvalid() {

        assertThrows(
                BusinessException.class,
                () -> availabilityService.checkAvailability(
                        null,
                        ROOM_TYPE_ID,
                        request
                )
        );

        verifyNoInteractions(hotelRepository, roomTypeRepository, inventoryRepository);
    }

    @Test
    void checkAvailability_shouldThrowException_whenRoomTypeIdIsInvalid() {

        assertThrows(
                BusinessException.class,
                () -> availabilityService.checkAvailability(
                        HOTEL_ID,
                        0L,
                        request
                )
        );

        verifyNoInteractions(hotelRepository, roomTypeRepository, inventoryRepository);
    }

    @Test
    void checkAvailability_shouldThrowException_whenCheckInDateIsInPast() {

        request.setCheckInDate(LocalDate.now().minusDays(1));
        request.setCheckOutDate(LocalDate.now().plusDays(1));

        assertThrows(
                BusinessException.class,
                () -> availabilityService.checkAvailability(
                        HOTEL_ID,
                        ROOM_TYPE_ID,
                        request
                )
        );
    }

    @Test
    void checkAvailability_shouldAllowCheckInToday() {

        LocalDate today = LocalDate.now();

        request.setCheckInDate(today);
        request.setCheckOutDate(today.plusDays(2));

        mockValidHotelAndRoomType();

        when(inventoryRepository
                .findByRoomTypeIdAndInventoryDateBetweenOrderByInventoryDateAsc(
                        anyLong(),
                        any(),
                        any()
                ))
                .thenReturn(List.of(
                        createInventory(today, 10, 2, 1, 1),
                        createInventory(today.plusDays(1), 10, 2, 1, 1)
                ));

        HotelAvailabilityResponse response =
                availabilityService.checkAvailability(
                        HOTEL_ID,
                        ROOM_TYPE_ID,
                        request
                );

        assertTrue(response.available());
        assertEquals(2, response.totalNights());
    }

    @Test
    void checkAvailability_shouldThrowException_whenCheckoutIsBeforeCheckin() {

        request.setCheckOutDate(checkInDate);

        assertThrows(
                BusinessException.class,
                () -> availabilityService.checkAvailability(
                        HOTEL_ID,
                        ROOM_TYPE_ID,
                        request
                )
        );
    }

    @Test
    void checkAvailability_shouldThrowException_whenStayExceedsMaximumNights() {

        request.setCheckOutDate(checkInDate.plusDays(31));

        assertThrows(
                BusinessException.class,
                () -> availabilityService.checkAvailability(
                        HOTEL_ID,
                        ROOM_TYPE_ID,
                        request
                )
        );
    }

    @Test
    void checkAvailability_shouldThrowException_whenAdultsAreZero() {

        request.setAdults(0);

        assertThrows(
                BusinessException.class,
                () -> availabilityService.checkAvailability(
                        HOTEL_ID,
                        ROOM_TYPE_ID,
                        request
                )
        );
    }

    @Test
    void checkAvailability_shouldThrowException_whenChildrenAreNegative() {

        request.setChildren(-1);

        assertThrows(
                BusinessException.class,
                () -> availabilityService.checkAvailability(
                        HOTEL_ID,
                        ROOM_TYPE_ID,
                        request
                )
        );
    }

    @Test
    void checkAvailability_shouldThrowException_whenRoomsAreZero() {

        request.setRooms(0);

        assertThrows(
                BusinessException.class,
                () -> availabilityService.checkAvailability(
                        HOTEL_ID,
                        ROOM_TYPE_ID,
                        request
                )
        );
    }

    // ---------------------------------------------------------
    // HELPER METHODS
    // ---------------------------------------------------------

    private void mockValidHotel() {

        when(hotelRepository.findById(HOTEL_ID))
                .thenReturn(Optional.of(hotel));
    }

    private void mockValidHotelAndRoomType() {

        mockValidHotel();

        when(roomTypeRepository.findByIdAndHotelId(
                ROOM_TYPE_ID,
                HOTEL_ID
        )).thenReturn(Optional.of(roomType));
    }

    private HotelAvailabilityRequest createRequest(
            LocalDate checkIn,
            LocalDate checkOut,
            int adults,
            int children,
            int rooms
    ) {
        HotelAvailabilityRequest availabilityRequest =
                new HotelAvailabilityRequest();

        availabilityRequest.setCheckInDate(checkIn);
        availabilityRequest.setCheckOutDate(checkOut);
        availabilityRequest.setAdults(adults);
        availabilityRequest.setChildren(children);
        availabilityRequest.setRooms(rooms);

        return availabilityRequest;
    }

    private HotelRoomInventory createInventory(
            LocalDate date,
            int totalRooms,
            int bookedRooms,
            int reservedRooms,
            int blockedRooms
    ) {
        return HotelRoomInventory.builder()
                .inventoryDate(date)
                .totalRooms(totalRooms)
                .bookedRooms(bookedRooms)
                .reservedRooms(reservedRooms)
                .blockedRooms(blockedRooms)
                .build();
    }
}
