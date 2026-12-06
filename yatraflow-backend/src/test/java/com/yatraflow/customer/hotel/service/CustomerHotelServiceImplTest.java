
package com.yatraflow.customer.hotel.service;

import com.yatraflow.admin.hotel.entity.Hotel;
import com.yatraflow.admin.hotel.entity.HotelImage;
import com.yatraflow.admin.hotel.enums.HotelAmenity;
import com.yatraflow.admin.hotel.enums.HotelCategory;
import com.yatraflow.admin.hotel.enums.HotelStatus;
import com.yatraflow.admin.hotel.repository.HotelImageRepository;
import com.yatraflow.admin.hotel.repository.HotelRepository;
import com.yatraflow.admin.hotel.repository.projection.HotelAmenitySummary;
import com.yatraflow.admin.hotel.repository.projection.HotelImageSummary;
import com.yatraflow.admin.location.entity.Location;
import com.yatraflow.customer.hotel.dto.request.CustomerHotelSearchRequest;
import com.yatraflow.customer.hotel.dto.response.CustomerHotelImageResponse;
import com.yatraflow.customer.hotel.dto.response.CustomerHotelListResponse;

import com.yatraflow.exception.ResourceNotFoundException;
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
import org.springframework.data.jpa.domain.Specification;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CustomerHotelServiceImplTest {

    @Mock
    private HotelRepository hotelRepository;

    @Mock
    private HotelImageRepository hotelImageRepository;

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
    // SUCCESSFUL HOTEL LISTING
    // -------------------------------------------------

    @Test
    void searchHotels_shouldReturnHotelsSuccessfully() {

        Hotel hotel = createHotel(1L, "Taj Hotel");

        Page<Hotel> hotelPage =
                new PageImpl<>(List.of(hotel), pageable, 1);

        when(hotelRepository.findAll(
                any(Specification.class), eq(pageable)
        )).thenReturn(hotelPage);

        when(hotelImageRepository.findImageSummariesByHotelIds(
                List.of(1L)
        )).thenReturn(List.of());

        when(hotelRepository.findAmenitiesByHotelIds(
                List.of(1L)
        )).thenReturn(List.of());

        Page<CustomerHotelListResponse> result =
                customerHotelService.searchHotels(
                        searchRequest, pageable
                );

        assertEquals(1, result.getTotalElements());
        assertEquals(1, result.getContent().size());

        CustomerHotelListResponse response =
                result.getContent().get(0);

        assertEquals(1L, response
                .hotelId());
        assertEquals("Taj Hotel", response.name());
        assertEquals("Mumbai", response.locationName());
        assertNull(response.featuredImageUrl());
        assertTrue(response.amenities().isEmpty());

        verify(hotelRepository).findAll(
                any(Specification.class), eq(pageable)
        );

        verify(hotelImageRepository)
                .findImageSummariesByHotelIds(List.of(1L));

        verify(hotelRepository)
                .findAmenitiesByHotelIds(List.of(1L));
    }

    // -------------------------------------------------
    // FEATURED IMAGE SELECTION
    // -------------------------------------------------

    @Test
    void searchHotels_shouldSelectFeaturedImage() {

        Hotel hotel = createHotel(1L, "Taj Hotel");

        Page<Hotel> hotelPage =
                new PageImpl<>(List.of(hotel), pageable, 1);

        HotelImageSummary normalImage =
                createImage(1L, "normal.jpg", false, 1);

        HotelImageSummary featuredImage =
                createImage(1L, "featured.jpg", true, 2);

        mockHotelPage(hotelPage);

        when(hotelImageRepository.findImageSummariesByHotelIds(
                List.of(1L)
        )).thenReturn(List.of(normalImage, featuredImage));

        when(hotelRepository.findAmenitiesByHotelIds(
                List.of(1L)
        )).thenReturn(List.of());

        Page<CustomerHotelListResponse> result =
                customerHotelService.searchHotels(
                        searchRequest, pageable
                );

        assertEquals(
                "featured.jpg",
                result.getContent().get(0).featuredImageUrl()
        );
    }

    // -------------------------------------------------
    // IMAGE FALLBACK
    // -------------------------------------------------

    @Test
    void searchHotels_shouldSelectFirstImageWhenNoFeaturedImageExists() {

        Hotel hotel = createHotel(1L, "Taj Hotel");

        Page<Hotel> hotelPage =
                new PageImpl<>(List.of(hotel), pageable, 1);

        HotelImageSummary secondImage =
                createImage(1L, "second.jpg", false, 2);

        HotelImageSummary firstImage =
                createImage(1L, "first.jpg", false, 1);

        mockHotelPage(hotelPage);

        when(hotelImageRepository.findImageSummariesByHotelIds(
                List.of(1L)
        )).thenReturn(List.of(secondImage, firstImage));

        when(hotelRepository.findAmenitiesByHotelIds(
                List.of(1L)
        )).thenReturn(List.of());

        Page<CustomerHotelListResponse> result =
                customerHotelService.searchHotels(
                        searchRequest, pageable
                );

        assertEquals(
                "first.jpg",
                result.getContent().get(0).featuredImageUrl()
        );
    }

    // -------------------------------------------------
    // NO IMAGES
    // -------------------------------------------------

    @Test
    void searchHotels_shouldReturnNullImageWhenNoImagesExist() {

        Hotel hotel = createHotel(1L, "Taj Hotel");

        mockHotelPage(
                new PageImpl<>(List.of(hotel), pageable, 1)
        );

        when(hotelImageRepository.findImageSummariesByHotelIds(
                List.of(1L)
        )).thenReturn(List.of());

        when(hotelRepository.findAmenitiesByHotelIds(
                List.of(1L)
        )).thenReturn(List.of());

        Page<CustomerHotelListResponse> result =
                customerHotelService.searchHotels(
                        searchRequest, pageable
                );

        assertNull(
                result.getContent().get(0).featuredImageUrl()
        );
    }

    // -------------------------------------------------
    // AMENITIES MAPPING
    // -------------------------------------------------

    @Test
    void searchHotels_shouldMapMultipleAmenities() {

        Hotel hotel = createHotel(1L, "Taj Hotel");

        mockHotelPage(
                new PageImpl<>(List.of(hotel), pageable, 1)
        );

        when(hotelImageRepository.findImageSummariesByHotelIds(
                List.of(1L)
        )).thenReturn(List.of());

        HotelAmenitySummary wifi =
                createAmenity(1L, HotelAmenity.FREE_WIFI);

        HotelAmenitySummary pool =
                createAmenity(1L, HotelAmenity.SWIMMING_POOL);

        when(hotelRepository.findAmenitiesByHotelIds(
                List.of(1L)
        )).thenReturn(List.of(wifi, pool));

        Page<CustomerHotelListResponse> result =
                customerHotelService.searchHotels(
                        searchRequest, pageable
                );

        CustomerHotelListResponse response =
                result.getContent().get(0);

        assertEquals(2, response.amenities().size());

        assertTrue(response.amenities()
                .contains(HotelAmenity.FREE_WIFI));

        assertTrue(response.amenities()
                .contains(HotelAmenity.SWIMMING_POOL));
    }

    // -------------------------------------------------
    // MULTIPLE HOTELS
    // -------------------------------------------------


    @Test
    void searchHotels_shouldMapImagesAndAmenitiesForMultipleHotels() {

        Hotel hotel1 = createHotel(1L, "Taj Hotel");
        Hotel hotel2 = createHotel(2L, "ITC Hotel");

        mockHotelPage(
                new PageImpl<>(
                        List.of(hotel1, hotel2),
                        pageable,
                        2
                )
        );

        // Create mocks BEFORE starting repository stubbing
        HotelImageSummary tajImage =
                createImage(1L, "taj.jpg", true, 1);

        HotelImageSummary itcImage =
                createImage(2L, "itc.jpg", true, 1);

        HotelAmenitySummary wifi =
                createAmenity(1L, HotelAmenity.FREE_WIFI);

        HotelAmenitySummary parking =
                createAmenity(2L, HotelAmenity.PARKING);

        // Now stub repository methods
        when(hotelImageRepository.findImageSummariesByHotelIds(
                List.of(1L, 2L)
        )).thenReturn(List.of(tajImage, itcImage));

        when(hotelRepository.findAmenitiesByHotelIds(
                List.of(1L, 2L)
        )).thenReturn(List.of(wifi, parking));

        // Execute
        Page<CustomerHotelListResponse> result =
                customerHotelService.searchHotels(
                        searchRequest, pageable
                );

        // Verify
        assertEquals(2, result.getTotalElements());

        assertEquals(
                "taj.jpg",
                result.getContent().get(0).featuredImageUrl()
        );

        assertEquals(
                "itc.jpg",
                result.getContent().get(1).featuredImageUrl()
        );

        assertTrue(result.getContent().get(0).amenities()
                .contains(HotelAmenity.FREE_WIFI));

        assertTrue(result.getContent().get(1).amenities()
                .contains(HotelAmenity.PARKING));

        verify(hotelImageRepository, times(1))
                .findImageSummariesByHotelIds(List.of(1L, 2L));

        verify(hotelRepository, times(1))
                .findAmenitiesByHotelIds(List.of(1L, 2L));
    }

    // -------------------------------------------------
    // EMPTY PAGE
    // -------------------------------------------------

    @Test
    void searchHotels_shouldReturnEmptyPageWithoutBatchQueries() {

        Page<Hotel> emptyPage =
                new PageImpl<>(List.of(), pageable, 0);

        mockHotelPage(emptyPage);

        Page<CustomerHotelListResponse> result =
                customerHotelService.searchHotels(
                        searchRequest, pageable
                );

        assertTrue(result.isEmpty());
        assertEquals(0, result.getTotalElements());

        verifyNoInteractions(hotelImageRepository);

        verify(hotelRepository, never())
                .findAmenitiesByHotelIds(anyList());
    }

    // -------------------------------------------------
    // PAGINATION
    // -------------------------------------------------

    @Test
    void searchHotels_shouldPreservePaginationMetadata() {

        Hotel hotel = createHotel(1L, "Taj Hotel");

        Page<Hotel> hotelPage =
                new PageImpl<>(
                        List.of(hotel),
                        PageRequest.of(1, 10),
                        25
                );

        Pageable secondPage = PageRequest.of(1, 10);

        when(hotelRepository.findAll(
                any(Specification.class), eq(secondPage)
        )).thenReturn(hotelPage);

        when(hotelImageRepository.findImageSummariesByHotelIds(
                List.of(1L)
        )).thenReturn(List.of());

        when(hotelRepository.findAmenitiesByHotelIds(
                List.of(1L)
        )).thenReturn(List.of());

        Page<CustomerHotelListResponse> result =
                customerHotelService.searchHotels(
                        searchRequest, secondPage
                );

        assertEquals(25, result.getTotalElements());
        assertEquals(1, result.getNumber());
        assertEquals(10, result.getSize());
        assertEquals(3, result.getTotalPages());
    }

    // -------------------------------------------------
    // HELPERS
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

    private HotelImageSummary createImage(
            Long hotelId,
            String imageUrl,
            boolean featured,
            Integer displayOrder
    ) {
        HotelImageSummary image = mock(
                HotelImageSummary.class,
                org.mockito.Mockito.withSettings().lenient()
        );

        when(image.getHotelId()).thenReturn(hotelId);
        when(image.getImageUrl()).thenReturn(imageUrl);
        when(image.getFeatured()).thenReturn(featured);
        when(image.getDisplayOrder()).thenReturn(displayOrder);

        return image;
    }

    private HotelAmenitySummary createAmenity(
            Long hotelId,
            HotelAmenity amenity
    ) {

        HotelAmenitySummary summary =
                mock(HotelAmenitySummary.class);

        when(summary.getHotelId()).thenReturn(hotelId);
        when(summary.getAmenity()).thenReturn(amenity);

        return summary;
    }

    private void mockHotelPage(Page<Hotel> hotelPage) {

        when(hotelRepository.findAll(
                any(Specification.class), eq(pageable)
        )).thenReturn(hotelPage);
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
                () -> assertEquals("taj-exterior.jpg",
                        result.get(0).imageUrl()),
                () -> assertEquals("Hotel exterior",
                        result.get(0).altText()),
                () -> assertEquals(1, result.get(0).displayOrder()),
                () -> assertTrue(result.get(0).featured()),

                () -> assertEquals(102L, result.get(1).imageId()),
                () -> assertEquals("taj-pool.jpg",
                        result.get(1).imageUrl()),
                () -> assertEquals("Swimming pool",
                        result.get(1).altText()),
                () -> assertEquals(2, result.get(1).displayOrder()),
                () -> assertFalse(result.get(1).featured())
        );

        verify(hotelRepository)
                .findActiveCustomerHotelById(
                        hotelId, HotelStatus.ACTIVE
                );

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
                .findActiveCustomerHotelById(
                        hotelId, HotelStatus.ACTIVE
                );

        verifyNoInteractions(hotelImageRepository);
    }

    // -------------------------------------------------
    // HOTEL IMAGE TEST HELPER
    // -------------------------------------------------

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
