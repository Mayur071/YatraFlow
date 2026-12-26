package com.yatraflow.admin.hotel.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.yatraflow.admin.hotel.dto.request.*;
import com.yatraflow.admin.hotel.dto.response.*;
import com.yatraflow.admin.hotel.enums.*;
import com.yatraflow.admin.hotel.services.HotelService;

import com.yatraflow.search.hotel.service.HotelBulkReindexService;
import com.yatraflow.security.jwt.JwtService;
import com.yatraflow.user.service.UserService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;

import org.springframework.http.MediaType;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Collections;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(
        value = HotelController.class,
        properties = {
                "cloudinary.cloud-name=test-cloud",
                "cloudinary.api-key=test-api-key",
                "cloudinary.api-secret=test-api-secret"
        }
)
@AutoConfigureMockMvc(addFilters = false)
class HotelControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private JwtService jwtService;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private HotelService hotelService;

    @MockitoBean
    private UserService userService;

    @MockitoBean
    private HotelBulkReindexService hotelBulkReindexService;

    private static final String BASE_URL = "/api/v1/admin/hotels";

    // =====================================================
    // HOTEL MANAGEMENT
    // =====================================================

    @Test
    void createHotel_shouldReturn201() throws Exception {

        HotelRequest request = validHotelRequest();

        when(hotelService.createHotel(any()))
                .thenReturn(null);

        mockMvc.perform(post(BASE_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated());

        verify(hotelService).createHotel(any(HotelRequest.class));
    }

    @Test
    void createHotel_withInvalidRequest_shouldReturn400() throws Exception {

        HotelRequest request = new HotelRequest();

        mockMvc.perform(post(BASE_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());

        verify(hotelService, never()).createHotel(any());
    }

    @Test
    void updateHotel_shouldReturn200() throws Exception {

        mockMvc.perform(put(BASE_URL + "/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validHotelRequest())))
                .andExpect(status().isOk());

        verify(hotelService).updateHotel(eq(1L), any());
    }

    @Test
    void updateHotel_withInvalidId_shouldReturn400() throws Exception {

        mockMvc.perform(put(BASE_URL + "/0")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validHotelRequest())))
                .andExpect(status().isBadRequest());

        verify(hotelService, never()).updateHotel(any(), any());
    }

    @Test
    void getHotelById_shouldReturn200() throws Exception {

        mockMvc.perform(get(BASE_URL + "/1"))
                .andExpect(status().isOk());

        verify(hotelService).getHotelById(1L);
    }

    @Test
    void getHotelBySlug_shouldReturn200() throws Exception {

        mockMvc.perform(get(BASE_URL + "/slug/test-hotel"))
                .andExpect(status().isOk());

        verify(hotelService).getHotelBySlug("test-hotel");
    }

    @Test
    void searchHotels_shouldReturn200() throws Exception {

        when(hotelService.searchHotels(any(), any()))
                .thenReturn(new PageImpl<>(
                        Collections.emptyList(),
                        PageRequest.of(0, 20),
                        0
                ));

        mockMvc.perform(get(BASE_URL)
                        .param("page", "0")
                        .param("size", "20"))
                .andExpect(status().isOk());

        verify(hotelService).searchHotels(any(), any());
    }

    @Test
    void searchHotels_withInvalidRating_shouldReturn400() throws Exception {

        mockMvc.perform(get(BASE_URL)
                        .param("minStarRating", "10"))
                .andExpect(status().isBadRequest());

        verify(hotelService, never()).searchHotels(any(), any());
    }

    @Test
    void deleteHotel_shouldReturn204() throws Exception {

        mockMvc.perform(delete(BASE_URL + "/1"))
                .andExpect(status().isNoContent());

        verify(hotelService).deleteHotel(1L);
    }

    @Test
    void activateHotel_shouldReturn200() throws Exception {

        mockMvc.perform(patch(BASE_URL + "/1/activate"))
                .andExpect(status().isOk());

        verify(hotelService).activateHotel(1L);
    }

    @Test
    void deactivateHotel_shouldReturn200() throws Exception {

        mockMvc.perform(patch(BASE_URL + "/1/deactivate"))
                .andExpect(status().isOk());

        verify(hotelService).deactivateHotel(1L);
    }

    @Test
    void featureHotel_shouldReturn200() throws Exception {

        mockMvc.perform(patch(BASE_URL + "/1/feature"))
                .andExpect(status().isOk());

        verify(hotelService).featureHotel(1L);
    }

    @Test
    void unfeatureHotel_shouldReturn200() throws Exception {

        mockMvc.perform(patch(BASE_URL + "/1/unfeature"))
                .andExpect(status().isOk());

        verify(hotelService).unfeatureHotel(1L);
    }

    @Test
    void updateHotelStatus_shouldReturn200() throws Exception {

        HotelStatusUpdateRequest request =
                new HotelStatusUpdateRequest();

        request.setStatus(HotelStatus.ACTIVE);

        mockMvc.perform(patch(BASE_URL + "/1/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk());

        verify(hotelService).updateHotelStatus(eq(1L), any());
    }

    @Test
    void updateHotelStatus_withInvalidRequest_shouldReturn400()
            throws Exception {

        HotelStatusUpdateRequest request =
                new HotelStatusUpdateRequest();

        mockMvc.perform(patch(BASE_URL + "/1/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());

        verify(hotelService, never()).updateHotelStatus(any(), any());
    }

    // =====================================================
    // HOTEL IMAGE MANAGEMENT
    // =====================================================

    @Test
    void addHotelImages_shouldReturn201() throws Exception {

        HotelImageRequest request = validImageRequest();

        mockMvc.perform(post(BASE_URL + "/1/images")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                Collections.singletonList(request))))
                .andExpect(status().isCreated());

        verify(hotelService).addHotelImages(eq(1L), anyList());
    }

    @Test
    void updateHotelImage_shouldReturn200() throws Exception {

        mockMvc.perform(put(BASE_URL + "/1/images/2")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validImageRequest())))
                .andExpect(status().isOk());

        verify(hotelService).updateHotelImage(eq(1L), eq(2L), any());
    }

    @Test
    void getHotelImageById_shouldReturn200() throws Exception {

        mockMvc.perform(get(BASE_URL + "/1/images/2"))
                .andExpect(status().isOk());

        verify(hotelService).getHotelImageById(1L, 2L);
    }

    @Test
    void getHotelImages_shouldReturn200() throws Exception {

        mockMvc.perform(get(BASE_URL + "/1/images"))
                .andExpect(status().isOk());

        verify(hotelService).getHotelImages(1L);
    }

    @Test
    void setFeaturedHotelImage_shouldReturn200() throws Exception {

        mockMvc.perform(patch(BASE_URL + "/1/images/2/featured"))
                .andExpect(status().isOk());

        verify(hotelService).setFeaturedHotelImage(1L, 2L);
    }

    @Test
    void reorderHotelImages_shouldReturn200() throws Exception {

        HotelImageReorderRequest request =
                new HotelImageReorderRequest();

        request.setImageIds(java.util.List.of(1L, 2L));

        mockMvc.perform(put(BASE_URL + "/1/images/reorder")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk());

        verify(hotelService).reorderHotelImages(eq(1L), any());
    }

    @Test
    void reorderHotelImages_withEmptyList_shouldReturn400()
            throws Exception {

        HotelImageReorderRequest request =
                new HotelImageReorderRequest();

        request.setImageIds(Collections.emptyList());

        mockMvc.perform(put(BASE_URL + "/1/images/reorder")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());

        verify(hotelService, never()).reorderHotelImages(any(), any());
    }

    @Test
    void removeHotelImage_shouldReturn204() throws Exception {

        mockMvc.perform(delete(BASE_URL + "/1/images/2"))
                .andExpect(status().isNoContent());

        verify(hotelService).removeHotelImage(1L, 2L);
    }

    // =====================================================
    // ROOM TYPE MANAGEMENT
    // =====================================================

    @Test
    void addRoomType_shouldReturn201() throws Exception {

        mockMvc.perform(post(BASE_URL + "/1/room-types")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                validRoomTypeRequest())))
                .andExpect(status().isCreated());

        verify(hotelService).addRoomType(eq(1L), any());
    }

    @Test
    void updateRoomType_shouldReturn200() throws Exception {

        mockMvc.perform(put(BASE_URL + "/1/room-types/2")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                validRoomTypeRequest())))
                .andExpect(status().isOk());

        verify(hotelService).updateRoomType(eq(1L), eq(2L), any());
    }

    @Test
    void getRoomTypeById_shouldReturn200() throws Exception {

        mockMvc.perform(get(BASE_URL + "/1/room-types/2"))
                .andExpect(status().isOk());

        verify(hotelService).getRoomTypeById(1L, 2L);
    }

    @Test
    void getRoomTypesByHotel_shouldReturn200() throws Exception {

        mockMvc.perform(get(BASE_URL + "/1/room-types"))
                .andExpect(status().isOk());

        verify(hotelService).getRoomTypesByHotel(1L);
    }

    @Test
    void deleteRoomType_shouldReturn204() throws Exception {

        mockMvc.perform(delete(BASE_URL + "/1/room-types/2"))
                .andExpect(status().isNoContent());

        verify(hotelService).deleteRoomType(1L, 2L);
    }

    @Test
    void activateRoomType_shouldReturn200() throws Exception {

        mockMvc.perform(patch(BASE_URL + "/1/room-types/2/activate"))
                .andExpect(status().isOk());

        verify(hotelService).activateRoomType(1L, 2L);
    }

    @Test
    void deactivateRoomType_shouldReturn200() throws Exception {

        mockMvc.perform(patch(BASE_URL + "/1/room-types/2/deactivate"))
                .andExpect(status().isOk());

        verify(hotelService).deactivateRoomType(1L, 2L);
    }

    // =====================================================
    // ROOM INVENTORY MANAGEMENT
    // =====================================================

    @Test
    void createRoomInventory_shouldReturn201() throws Exception {

        mockMvc.perform(post(BASE_URL + "/1/room-types/2/inventory")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                validInventoryRequest())))
                .andExpect(status().isCreated());

        verify(hotelService).createRoomInventory(eq(1L), eq(2L), any());
    }

    @Test
    void updateRoomInventory_shouldReturn200() throws Exception {

        mockMvc.perform(put(BASE_URL + "/1/room-types/2/inventory/3")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                validInventoryRequest())))
                .andExpect(status().isOk());

        verify(hotelService).updateRoomInventory(
                eq(1L), eq(2L), eq(3L), any());
    }

    @Test
    void getRoomInventoryById_shouldReturn200() throws Exception {

        mockMvc.perform(get(BASE_URL + "/1/room-types/2/inventory/3"))
                .andExpect(status().isOk());

        verify(hotelService).getRoomInventoryById(1L, 2L, 3L);
    }

    @Test
    void getRoomInventory_shouldReturn200() throws Exception {

        mockMvc.perform(get(BASE_URL + "/1/room-types/2/inventory"))
                .andExpect(status().isOk());

        verify(hotelService).getRoomInventory(1L, 2L);
    }

    @Test
    void getRoomInventoryByDateRange_shouldReturn200() throws Exception {

        mockMvc.perform(get(BASE_URL + "/1/room-types/2/inventory/date-range")
                        .param("startDate", "2027-01-01")
                        .param("endDate", "2027-01-10"))
                .andExpect(status().isOk());

        verify(hotelService).getRoomInventoryByDateRange(
                eq(1L),
                eq(2L),
                eq(LocalDate.of(2027, 1, 1)),
                eq(LocalDate.of(2027, 1, 10))
        );
    }

    @Test
    void bulkUpdateInventory_shouldReturn200() throws Exception {

        HotelBulkInventoryRequest request =
                new HotelBulkInventoryRequest();

        request.setInventories(
                java.util.List.of(validInventoryRequest())
        );

        mockMvc.perform(put(BASE_URL + "/1/room-types/2/inventory/bulk")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk());

        verify(hotelService).bulkUpdateInventory(eq(1L), eq(2L), any());
    }

    @Test
    void deleteRoomInventory_shouldReturn204() throws Exception {

        mockMvc.perform(delete(BASE_URL + "/1/room-types/2/inventory/3"))
                .andExpect(status().isNoContent());

        verify(hotelService).deleteRoomInventory(1L, 2L, 3L);
    }

    // =====================================================
    // TEST REQUEST BUILDERS
    // =====================================================

    private HotelRequest validHotelRequest() {

        HotelRequest request = new HotelRequest();

        request.setName("Test Hotel");
        request.setCategory(HotelCategory.STANDARD);
        request.setLocationId(1L);
        request.setAddress("Test Address");
        request.setStarRating(4);

        return request;
    }

    private HotelImageRequest validImageRequest() {

        HotelImageRequest request = new HotelImageRequest();

        request.setImageUrl("https://example.com/hotel.jpg");
        request.setAltText("Hotel image");
        request.setDisplayOrder(0);
        request.setFeatured(false);

        return request;
    }

    private HotelRoomTypeRequest validRoomTypeRequest() {

        HotelRoomTypeRequest request = new HotelRoomTypeRequest();

        request.setName("Deluxe Room");
        request.setCategory(RoomTypeCategory.DELUXE);

        request.setMaxOccupancy(2);
        request.setMaxAdults(2);
        request.setMaxChildren(0);

        request.setIncludedAdults(2);
        request.setIncludedChildren(0);

        request.setBedCount(1);
        request.setBedDescription("King Bed");

        request.setTotalRooms(10);

        request.setBasePricePerNight(new BigDecimal("5000"));
        request.setExtraAdultPrice(new BigDecimal("500"));
        request.setExtraChildPrice(new BigDecimal("300"));

        request.setBreakfastIncluded(false);
        request.setRefundable(true);

        return request;
    }

    private HotelRoomInventoryRequest validInventoryRequest() {

        HotelRoomInventoryRequest request =
                new HotelRoomInventoryRequest();

        request.setInventoryDate(LocalDate.now());
        request.setTotalRooms(10);
        request.setPricePerNight(new BigDecimal("5000"));

        return request;
    }
}