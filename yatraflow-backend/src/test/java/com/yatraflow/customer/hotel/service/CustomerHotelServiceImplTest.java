
package com.yatraflow.customer.hotel.service;

import com.yatraflow.admin.hotel.entity.Hotel;
import com.yatraflow.admin.hotel.entity.HotelImage;
import com.yatraflow.admin.hotel.enums.HotelAmenity;
import com.yatraflow.admin.hotel.enums.HotelCategory;
import com.yatraflow.admin.hotel.enums.HotelStatus;
import com.yatraflow.admin.hotel.repository.HotelImageRepository;
import com.yatraflow.admin.hotel.repository.HotelRepository;
import com.yatraflow.admin.hotel.repository.HotelRoomInventoryRepository;
import com.yatraflow.admin.hotel.repository.HotelRoomTypeRepository;
import com.yatraflow.admin.location.entity.Location;
import com.yatraflow.customer.hotel.dto.request.CustomerHotelSearchRequest;
import com.yatraflow.customer.hotel.dto.response.CustomerHotelImageResponse;
import com.yatraflow.customer.hotel.dto.response.CustomerHotelListResponse;
import com.yatraflow.exception.ResourceNotFoundException;
import com.yatraflow.search.hotel.document.HotelSearchDocument;
import com.yatraflow.search.hotel.dto.HotelSearchCriteria;
import com.yatraflow.search.hotel.service.HotelSearchService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CustomerHotelServiceImplTest {

    @Mock
    private HotelRepository hotelRepository;

    @Mock
    private HotelImageRepository hotelImageRepository;

    @Mock
    private HotelRoomTypeRepository hotelRoomTypeRepository;

    @Mock
    private HotelRoomInventoryRepository hotelRoomInventoryRepository;

    @Mock
    private HotelSearchService hotelSearchService;

    @InjectMocks
    private CustomerHotelServiceImpl customerHotelService;

    private Pageable pageable;
    private CustomerHotelSearchRequest searchRequest;

    @BeforeEach
    void setUp() {
        pageable = PageRequest.of(0, 10);
        searchRequest = new CustomerHotelSearchRequest();
    }

    // -------------------------------------------------
    // ELASTICSEARCH HOTEL SEARCH
    // -------------------------------------------------

    @Test
    void searchHotels_shouldReturnHotelsSuccessfully() {

        HotelSearchDocument document =
                createSearchDocument(1L, "Taj Hotel", null, Set.of());

        stubSearchResults(List.of(document), pageable, 1);

        Page<CustomerHotelListResponse> result =
                customerHotelService.searchHotels(searchRequest, pageable);

        assertEquals(1, result.getTotalElements());
        assertEquals(1, result.getContent().size());

        CustomerHotelListResponse response = result.getContent().get(0);

        assertAll(
                () -> assertEquals(1L, response.hotelId()),
                () -> assertEquals("Taj Hotel", response.name()),
                () -> assertEquals("Mumbai", response.locationName()),
                () -> assertNull(response.featuredImageUrl()),
                () -> assertTrue(response.amenities().isEmpty())
        );

        verify(hotelSearchService).searchHotels(
                any(HotelSearchCriteria.class), eq(pageable)
        );

        verifyNoInteractions(hotelRepository, hotelImageRepository);
    }

    // -------------------------------------------------
    // FEATURED IMAGE MAPPING FROM ELASTICSEARCH
    // -------------------------------------------------

    @Test
    void searchHotels_shouldMapFeaturedImageFromSearchDocument() {

        HotelSearchDocument document =
                createSearchDocument(
                        1L,
                        "Taj Hotel",
                        "featured.jpg",
                        Set.of()
                );

        stubSearchResults(List.of(document), pageable, 1);

        Page<CustomerHotelListResponse> result =
                customerHotelService.searchHotels(searchRequest, pageable);

        assertEquals(
                "featured.jpg",
                result.getContent().get(0).featuredImageUrl()
        );

        verify(hotelSearchService).searchHotels(
                any(HotelSearchCriteria.class), eq(pageable)
        );

        verifyNoInteractions(hotelRepository, hotelImageRepository);
    }

    // -------------------------------------------------
    // NULL IMAGE MAPPING
    // -------------------------------------------------

    @Test
    void searchHotels_shouldReturnNullImageWhenNoFeaturedImageExists() {

        HotelSearchDocument document =
                createSearchDocument(1L, "Taj Hotel", null, Set.of());

        stubSearchResults(List.of(document), pageable, 1);

        Page<CustomerHotelListResponse> result =
                customerHotelService.searchHotels(searchRequest, pageable);

        assertNull(result.getContent().get(0).featuredImageUrl());

        verify(hotelSearchService).searchHotels(
                any(HotelSearchCriteria.class), eq(pageable)
        );
    }

    // -------------------------------------------------
    // AMENITIES MAPPING FROM ELASTICSEARCH
    // -------------------------------------------------

    @Test
    void searchHotels_shouldMapMultipleAmenities() {

        Set<HotelAmenity> amenities = Set.of(
                HotelAmenity.FREE_WIFI,
                HotelAmenity.SWIMMING_POOL
        );

        HotelSearchDocument document =
                createSearchDocument(1L, "Taj Hotel", null, amenities);

        stubSearchResults(List.of(document), pageable, 1);

        Page<CustomerHotelListResponse> result =
                customerHotelService.searchHotels(searchRequest, pageable);

        CustomerHotelListResponse response = result.getContent().get(0);

        assertEquals(2, response.amenities().size());
        assertTrue(response.amenities().contains(HotelAmenity.FREE_WIFI));
        assertTrue(response.amenities().contains(HotelAmenity.SWIMMING_POOL));

        verify(hotelSearchService).searchHotels(
                any(HotelSearchCriteria.class), eq(pageable)
        );

        verifyNoInteractions(hotelRepository, hotelImageRepository);
    }

    // -------------------------------------------------
    // MULTIPLE HOTELS MAPPING
    // -------------------------------------------------

    @Test
    void searchHotels_shouldMapMultipleHotelsFromSearchDocuments() {

        HotelSearchDocument tajHotel =
                createSearchDocument(
                        1L,
                        "Taj Hotel",
                        "taj.jpg",
                        Set.of(HotelAmenity.FREE_WIFI)
                );

        HotelSearchDocument itcHotel =
                createSearchDocument(
                        2L,
                        "ITC Hotel",
                        "itc.jpg",
                        Set.of(HotelAmenity.PARKING)
                );

        stubSearchResults(
                List.of(tajHotel, itcHotel),
                pageable,
                2
        );

        Page<CustomerHotelListResponse> result =
                customerHotelService.searchHotels(searchRequest, pageable);

        assertEquals(2, result.getTotalElements());
        assertEquals(2, result.getContent().size());

        CustomerHotelListResponse tajResponse = result.getContent().get(0);
        CustomerHotelListResponse itcResponse = result.getContent().get(1);

        assertAll(
                () -> assertEquals("Taj Hotel", tajResponse.name()),
                () -> assertEquals("taj.jpg", tajResponse.featuredImageUrl()),
                () -> assertTrue(
                        tajResponse.amenities().contains(HotelAmenity.FREE_WIFI)
                ),

                () -> assertEquals("ITC Hotel", itcResponse.name()),
                () -> assertEquals("itc.jpg", itcResponse.featuredImageUrl()),
                () -> assertTrue(
                        itcResponse.amenities().contains(HotelAmenity.PARKING)
                )
        );

        verify(hotelSearchService).searchHotels(
                any(HotelSearchCriteria.class), eq(pageable)
        );

        verifyNoInteractions(hotelRepository, hotelImageRepository);
    }

    // -------------------------------------------------
    // EMPTY SEARCH RESULTS
    // -------------------------------------------------

    @Test
    void searchHotels_shouldReturnEmptyPageWithoutDatabaseQueries() {

        stubSearchResults(List.of(), pageable, 0);

        Page<CustomerHotelListResponse> result =
                customerHotelService.searchHotels(searchRequest, pageable);

        assertNotNull(result);
        assertTrue(result.isEmpty());
        assertEquals(0, result.getTotalElements());

        verify(hotelSearchService).searchHotels(
                any(HotelSearchCriteria.class), eq(pageable)
        );

        verifyNoInteractions(hotelRepository, hotelImageRepository);
    }

    // -------------------------------------------------
    // PAGINATION
    // -------------------------------------------------

    @Test
    void searchHotels_shouldPreservePaginationMetadata() {

        Pageable secondPage = PageRequest.of(1, 10);

        HotelSearchDocument document =
                createSearchDocument(11L, "Taj Hotel", null, Set.of());

        stubSearchResults(List.of(document), secondPage, 25);

        Page<CustomerHotelListResponse> result =
                customerHotelService.searchHotels(searchRequest, secondPage);

        assertEquals(25, result.getTotalElements());
        assertEquals(1, result.getNumber());
        assertEquals(10, result.getSize());
        assertEquals(3, result.getTotalPages());
        assertEquals(1, result.getContent().size());

        verify(hotelSearchService).searchHotels(
                any(HotelSearchCriteria.class), eq(secondPage)
        );
    }

    // -------------------------------------------------
    // ELASTICSEARCH TEST HELPERS
    // -------------------------------------------------

    private void stubSearchResults(
            List<HotelSearchDocument> documents,
            Pageable requestedPage,
            long totalElements
    ) {
        Page<HotelSearchDocument> searchPage =
                new PageImpl<>(documents, requestedPage, totalElements);

        when(hotelSearchService.searchHotels(
                any(HotelSearchCriteria.class),
                eq(requestedPage)
        )).thenReturn(searchPage);
    }

    private HotelSearchDocument createSearchDocument(
            Long id,
            String name,
            String featuredImageUrl,
            Set<HotelAmenity> amenities
    ) {
        return HotelSearchDocument.builder()
                .id(id.toString())
                .name(name)
                .slug(name.toLowerCase().replace(" ", "-"))
                .category(HotelCategory.LUXURY)
                .starRating(5)
                .locationName("Mumbai")
                .locationDisplayName("Mumbai")
                .state("Maharashtra")
                .country("India")
                .address("Mumbai, Maharashtra")
                .featuredImageUrl(featuredImageUrl)
                .amenities(amenities)
                .featured(false)
                .active(true)
                .build();
    }

    // -------------------------------------------------
    // HOTEL IMAGE GALLERY
    // -------------------------------------------------

    @Test
    void getHotelImages_shouldReturnImagesSuccessfully() {

        Long hotelId = 1L;

        Hotel hotel = createHotel(hotelId, "Taj Hotel");

        HotelImage image1 = createHotelImage(
                101L, "taj-exterior.jpg",
                "Hotel exterior", 1, true
        );

        HotelImage image2 = createHotelImage(
                102L, "taj-pool.jpg",
                "Swimming pool", 2, false
        );

        when(hotelRepository.findActiveCustomerHotelById(
                hotelId, HotelStatus.ACTIVE
        )).thenReturn(Optional.of(hotel));

        when(hotelImageRepository
                .findByHotelIdOrderByDisplayOrderAsc(hotelId))
                .thenReturn(List.of(image1, image2));

        List<CustomerHotelImageResponse> result =
                customerHotelService.getHotelImages(hotelId);

        assertEquals(2, result.size());

        assertAll(
                () -> assertEquals(101L, result.get(0).imageId()),
                () -> assertEquals(
                        "taj-exterior.jpg", result.get(0).imageUrl()
                ),
                () -> assertEquals(
                        "Hotel exterior", result.get(0).altText()
                ),
                () -> assertEquals(1, result.get(0).displayOrder()),
                () -> assertTrue(result.get(0).featured()),

                () -> assertEquals(102L, result.get(1).imageId()),
                () -> assertEquals(
                        "taj-pool.jpg", result.get(1).imageUrl()
                ),
                () -> assertEquals(
                        "Swimming pool", result.get(1).altText()
                ),
                () -> assertEquals(2, result.get(1).displayOrder()),
                () -> assertFalse(result.get(1).featured())
        );

        verify(hotelRepository)
                .findActiveCustomerHotelById(hotelId, HotelStatus.ACTIVE);

        verify(hotelImageRepository)
                .findByHotelIdOrderByDisplayOrderAsc(hotelId);
    }

    @Test
    void getHotelImages_whenNoImagesExist_shouldReturnEmptyList() {

        Long hotelId = 1L;

        Hotel hotel = createHotel(hotelId, "Taj Hotel");

        when(hotelRepository.findActiveCustomerHotelById(
                hotelId, HotelStatus.ACTIVE
        )).thenReturn(Optional.of(hotel));

        when(hotelImageRepository
                .findByHotelIdOrderByDisplayOrderAsc(hotelId))
                .thenReturn(List.of());

        List<CustomerHotelImageResponse> result =
                customerHotelService.getHotelImages(hotelId);

        assertNotNull(result);
        assertTrue(result.isEmpty());

        verify(hotelImageRepository)
                .findByHotelIdOrderByDisplayOrderAsc(hotelId);
    }

    @Test
    void getHotelImages_whenHotelNotFound_shouldThrowException() {

        Long hotelId = 999L;

        when(hotelRepository.findActiveCustomerHotelById(
                hotelId, HotelStatus.ACTIVE
        )).thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> customerHotelService.getHotelImages(hotelId)
        );

        verify(hotelRepository)
                .findActiveCustomerHotelById(hotelId, HotelStatus.ACTIVE);

        verifyNoInteractions(hotelImageRepository);
    }

    // -------------------------------------------------
    // HOTEL IMAGE GALLERY HELPERS
    // -------------------------------------------------

    private Hotel createHotel(Long id, String name) {

        Location location = new Location();
        location.setId(100L);
        location.setName("Mumbai");
        location.setDisplayName("Mumbai");
        location.setState("Maharashtra");
        location.setCountry("India");

        Hotel hotel = new Hotel();
        hotel.setId(id);
        hotel.setName(name);
        hotel.setSlug(name.toLowerCase().replace(" ", "-"));
        hotel.setCategory(HotelCategory.LUXURY);
        hotel.setStarRating(5);
        hotel.setAddress("Mumbai, Maharashtra");
        hotel.setFeatured(false);
        hotel.setLocation(location);

        return hotel;
    }

    private HotelImage createHotelImage(
            Long id,
            String imageUrl,
            String altText,
            Integer displayOrder,
            Boolean featured
    ) {
        HotelImage image = new HotelImage();

        image.setId(id);
        image.setImageUrl(imageUrl);
        image.setAltText(altText);
        image.setDisplayOrder(displayOrder);
        image.setFeatured(featured);

        return image;
    }
}
