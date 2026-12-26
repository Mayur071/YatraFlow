package com.yatraflow.admin.hotel.services;

import com.yatraflow.admin.hotel.dto.request.HotelRequest;
import com.yatraflow.admin.hotel.dto.request.HotelRoomTypeRequest;
import com.yatraflow.admin.hotel.dto.request.HotelStatusUpdateRequest;
import com.yatraflow.admin.hotel.dto.response.HotelResponse;
import com.yatraflow.admin.hotel.dto.response.HotelRoomTypeResponse;
import com.yatraflow.admin.hotel.entity.Hotel;
import com.yatraflow.admin.hotel.entity.HotelRoomType;
import com.yatraflow.admin.hotel.enums.HotelStatus;
import com.yatraflow.admin.hotel.enums.RoomTypeCategory;
import com.yatraflow.admin.hotel.mapper.HotelMapper;
import com.yatraflow.admin.hotel.mapper.HotelImageMapper;
import com.yatraflow.admin.hotel.mapper.HotelRoomTypeMapper;
import com.yatraflow.admin.hotel.mapper.HotelRoomTypeInventoryMapper;
import com.yatraflow.admin.hotel.repository.HotelImageRepository;
import com.yatraflow.admin.hotel.repository.HotelRepository;
import com.yatraflow.admin.hotel.repository.HotelRoomInventoryRepository;
import com.yatraflow.admin.hotel.repository.HotelRoomTypeRepository;
import com.yatraflow.admin.hotel.services.impl.HotelServiceImpl;
import com.yatraflow.admin.location.entity.Location;
import com.yatraflow.admin.location.repository.LocationRepository;
import com.yatraflow.common.outbox.OutboxEventPublisher;
import com.yatraflow.common.storage.ImageStorageService;
import com.yatraflow.exception.BusinessException;
import com.yatraflow.exception.ResourceAlreadyExistsException;
import com.yatraflow.exception.ResourceNotFoundException;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class HotelServiceImplTest {

    @Mock
    private HotelRepository hotelRepository;

    @Mock
    private HotelImageRepository hotelImageRepository;

    @Mock
    private HotelRoomTypeRepository hotelRoomTypeRepository;

    @Mock
    private HotelRoomInventoryRepository hotelRoomInventoryRepository;

    @Mock
    private LocationRepository locationRepository;

    @Mock
    private HotelMapper hotelMapper;

    @Mock
    private OutboxEventPublisher outboxEventPublisher;

    @Mock
    private ImageStorageService imageStorageService;

    @Mock
    private HotelImageMapper hotelImageMapper;

    @Mock
    private HotelRoomTypeMapper hotelRoomTypeMapper;

    @Mock
    private HotelRoomTypeInventoryMapper inventoryMapper;

    @InjectMocks
    private HotelServiceImpl hotelService;


    private HotelRequest validHotelRequest() {

        HotelRequest request = new HotelRequest();

        request.setName("Test Hotel");
        request.setLocationId(10L);

        return request;
    }

    private HotelRoomTypeRequest validRoomTypeRequest() {

        HotelRoomTypeRequest request = new HotelRoomTypeRequest();

        request.setName("Deluxe Room");
        request.setCategory(RoomTypeCategory.DELUXE);
        request.setDescription("Spacious deluxe room");

        // Occupancy
        request.setMaxOccupancy(3);
        request.setMaxAdults(2);
        request.setMaxChildren(1);
        request.setIncludedAdults(2);
        request.setIncludedChildren(0);

        // Bed configuration
        request.setBedCount(1);
        request.setBedDescription("King Size Bed");

        // Inventory
        request.setTotalRooms(10);

        // Pricing
        request.setBasePricePerNight(new BigDecimal("3000.00"));
        request.setExtraAdultPrice(new BigDecimal("1000.00"));
        request.setExtraChildPrice(new BigDecimal("500.00"));

        request.setBreakfastIncluded(false);
        request.setRefundable(true);

        return request;
    }


    // 1. CREATE HOTEL - SUCCESS

    @Test
    void createHotel_whenValidRequest_shouldCreateAndReturnResponse() {

        HotelRequest request = validHotelRequest();

        Location location = mock(Location.class);
        Hotel hotel = mock(Hotel.class);
        HotelResponse response = mock(HotelResponse.class);

        when(locationRepository.findById(10L))
                .thenReturn(Optional.of(location));

        when(location.isActive())
                .thenReturn(true);

        when(location.getId())
                .thenReturn(10L);

        when(hotelRepository.existsByNameIgnoreCaseAndLocationId(
                "Test Hotel", 10L))
                .thenReturn(false);

        when(hotelMapper.toEntity(request, location))
                .thenReturn(hotel);

        when(hotelRepository.existsByHotelCode(anyString()))
                .thenReturn(false);

        when(hotelRepository.existsBySlug(anyString()))
                .thenReturn(false);

        when(hotelRepository.save(hotel))
                .thenReturn(hotel);

        when(hotelMapper.toResponse(hotel))
                .thenReturn(response);


        HotelResponse result = hotelService.createHotel(request);


        assertSame(response, result);

        verify(hotel).setHotelCode(anyString());
        verify(hotel).setSlug(anyString());

        verify(hotelRepository).save(hotel);
    }


    // 2. CREATE HOTEL - DUPLICATE NAME

    @Test
    void createHotel_whenNameAlreadyExists_shouldThrow() {

        HotelRequest request = validHotelRequest();

        Location location = mock(Location.class);

        when(locationRepository.findById(10L))
                .thenReturn(Optional.of(location));

        when(location.isActive())
                .thenReturn(true);

        when(location.getId())
                .thenReturn(10L);

        when(hotelRepository.existsByNameIgnoreCaseAndLocationId(
                "Test Hotel", 10L))
                .thenReturn(true);


        assertThrows(
                ResourceAlreadyExistsException.class,
                () -> hotelService.createHotel(request)
        );

        verify(hotelRepository, never()).save(any());
    }


    // 3. CREATE HOTEL - INACTIVE LOCATION

    @Test
    void createHotel_whenLocationInactive_shouldThrowBusinessException() {

        HotelRequest request = validHotelRequest();

        Location location = mock(Location.class);

        when(locationRepository.findById(10L))
                .thenReturn(Optional.of(location));

        when(location.isActive())
                .thenReturn(false);


        assertThrows(
                BusinessException.class,
                () -> hotelService.createHotel(request)
        );

        verify(hotelRepository, never()).save(any());
    }


    // 4. GET HOTEL BY ID - SUCCESS

    @Test
    void getHotelById_whenHotelExists_shouldReturnResponse() {

        Hotel hotel = mock(Hotel.class);
        HotelResponse response = mock(HotelResponse.class);

        when(hotelRepository.findById(1L))
                .thenReturn(Optional.of(hotel));

        when(hotelMapper.toResponse(hotel))
                .thenReturn(response);


        HotelResponse result = hotelService.getHotelById(1L);


        assertSame(response, result);
    }


    // 5. GET HOTEL BY ID - NOT FOUND

    @Test
    void getHotelById_whenHotelMissing_shouldThrowNotFound() {

        when(hotelRepository.findById(99L))
                .thenReturn(Optional.empty());


        assertThrows(
                ResourceNotFoundException.class,
                () -> hotelService.getHotelById(99L)
        );

        verify(hotelMapper, never()).toResponse(any());
    }


    // 6. GET HOTEL BY SLUG - SUCCESS

    @Test
    void getHotelBySlug_whenHotelExists_shouldReturnResponse() {

        Hotel hotel = mock(Hotel.class);
        HotelResponse response = mock(HotelResponse.class);

        when(hotelRepository.findBySlug("test-hotel"))
                .thenReturn(Optional.of(hotel));

        when(hotelMapper.toResponse(hotel))
                .thenReturn(response);


        HotelResponse result = hotelService.getHotelBySlug("test-hotel");


        assertSame(response, result);
    }


    // 7. UPDATE HOTEL STATUS

    @Test
    void updateHotelStatus_shouldSetRequestedStatus() {

        Hotel hotel = mock(Hotel.class);
        HotelResponse response = mock(HotelResponse.class);

        HotelStatusUpdateRequest request =
                new HotelStatusUpdateRequest();

        request.setStatus(HotelStatus.SUSPENDED);


        when(hotelRepository.findById(1L))
                .thenReturn(Optional.of(hotel));

        when(hotelMapper.toResponse(hotel))
                .thenReturn(response);


        HotelResponse result =
                hotelService.updateHotelStatus(1L, request);


        assertSame(response, result);

        verify(hotel).setStatus(HotelStatus.SUSPENDED);
    }


    // 8. DELETE HOTEL - BLOCKED IF ROOM TYPES EXIST

    @Test
    void deleteHotel_whenRoomTypesExist_shouldThrowAndNotDelete() {

        Hotel hotel = mock(Hotel.class);

        when(hotelRepository.findById(1L))
                .thenReturn(Optional.of(hotel));

        when(hotelRoomTypeRepository.existsByHotelId(1L))
                .thenReturn(true);


        assertThrows(
                BusinessException.class,
                () -> hotelService.deleteHotel(1L)
        );

        verify(hotelRepository, never())
                .delete(any(Hotel.class));
    }


    // 9. ACTIVATE HOTEL

    @Test
    void activateHotel_shouldSetActiveTrue() {

        Hotel hotel = mock(Hotel.class);
        HotelResponse response = mock(HotelResponse.class);

        when(hotelRepository.findById(1L))
                .thenReturn(Optional.of(hotel));

        when(hotelMapper.toResponse(hotel))
                .thenReturn(response);


        HotelResponse result =
                hotelService.activateHotel(1L);


        assertSame(response, result);

        verify(hotel).setActive(true);
    }


    // 10. DEACTIVATE HOTEL

    @Test
    void deactivateHotel_shouldSetActiveFalse() {

        Hotel hotel = mock(Hotel.class);
        HotelResponse response = mock(HotelResponse.class);

        when(hotelRepository.findById(1L))
                .thenReturn(Optional.of(hotel));

        when(hotelMapper.toResponse(hotel))
                .thenReturn(response);


        HotelResponse result =
                hotelService.deactivateHotel(1L);


        assertSame(response, result);

        verify(hotel).setActive(false);
    }


    // 11. FEATURE HOTEL

    @Test
    void featureHotel_shouldSetFeaturedTrue() {

        Hotel hotel = mock(Hotel.class);
        HotelResponse response = mock(HotelResponse.class);

        when(hotelRepository.findById(1L))
                .thenReturn(Optional.of(hotel));

        when(hotelMapper.toResponse(hotel))
                .thenReturn(response);


        HotelResponse result =
                hotelService.featureHotel(1L);


        assertSame(response, result);

        verify(hotel).setFeatured(true);
    }


    // 12. UNFEATURE HOTEL

    @Test
    void unfeatureHotel_shouldSetFeaturedFalse() {

        Hotel hotel = mock(Hotel.class);
        HotelResponse response = mock(HotelResponse.class);

        when(hotelRepository.findById(1L))
                .thenReturn(Optional.of(hotel));

        when(hotelMapper.toResponse(hotel))
                .thenReturn(response);


        HotelResponse result =
                hotelService.unfeatureHotel(1L);


        assertSame(response, result);

        verify(hotel).setFeatured(false);
    }

    @Test
    void addRoomType_whenIncludedAdultsExceedMaxAdults_shouldThrowBusinessException() {

        HotelRoomTypeRequest request = validRoomTypeRequest();
        request.setIncludedAdults(3);
        request.setMaxAdults(2);

        when(hotelRepository.findById(1L))
                .thenReturn(Optional.of(new Hotel()));

        assertThrows(
                BusinessException.class,
                () -> hotelService.addRoomType(1L, request)
        );

        verify(hotelRoomTypeRepository, never()).save(any());
    }

    @Test
    void addRoomType_whenIncludedChildrenExceedMaxChildren_shouldThrowBusinessException() {

        HotelRoomTypeRequest request = validRoomTypeRequest();
        request.setIncludedChildren(2);
        request.setMaxChildren(1);

        when(hotelRepository.findById(1L))
                .thenReturn(Optional.of(new Hotel()));

        assertThrows(
                BusinessException.class,
                () -> hotelService.addRoomType(1L, request)
        );

        verify(hotelRoomTypeRepository, never()).save(any());
    }

    @Test
    void addRoomType_whenIncludedGuestsExceedMaxOccupancy_shouldThrowBusinessException() {

        HotelRoomTypeRequest request = validRoomTypeRequest();

        request.setMaxOccupancy(2);
        request.setMaxAdults(2);
        request.setMaxChildren(1);

        request.setIncludedAdults(2);
        request.setIncludedChildren(1);

        when(hotelRepository.findById(1L))
                .thenReturn(Optional.of(new Hotel()));

        assertThrows(
                BusinessException.class,
                () -> hotelService.addRoomType(1L, request)
        );

        verify(hotelRoomTypeRepository, never()).save(any());
    }

    @Test
    void addRoomType_whenValidOccupancy_shouldCreateRoomType() {

        HotelRoomTypeRequest request = validRoomTypeRequest();

        Hotel hotel = new Hotel();
        HotelRoomType roomType = new HotelRoomType();
        HotelRoomTypeResponse response = new HotelRoomTypeResponse(
                1L,
                1L,
                "ROOM-001",
                "Deluxe Room",
                "Spacious deluxe room",
                RoomTypeCategory.DELUXE,
                3,
                2,
                1,
                2,
                0,
                1,
                "King Size Bed",
                10,
                new BigDecimal("3000.00"),
                new BigDecimal("1000.00"),
                new BigDecimal("500.00"),
                false,
                true,
                true
        );

        when(hotelRepository.findById(1L))
                .thenReturn(Optional.of(hotel));

        when(hotelRoomTypeRepository.findByHotelIdAndNameIgnoreCase(
                1L, request.getName().trim()))
                .thenReturn(Optional.empty());

        when(hotelRoomTypeRepository.existsByRoomTypeCode(anyString()))
                .thenReturn(false);

        when(hotelRoomTypeMapper.toEntity(request, hotel))
                .thenReturn(roomType);

        when(hotelRoomTypeRepository.save(roomType))
                .thenReturn(roomType);

        when(hotelRoomTypeMapper.toResponse(roomType))
                .thenReturn(response);

        HotelRoomTypeResponse result =
                hotelService.addRoomType(1L, request);

        assertSame(response, result);

        verify(hotelRoomTypeRepository).save(roomType);
    }

}
