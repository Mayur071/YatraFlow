
package com.yatraflow.search.hotel.service;

import com.yatraflow.admin.hotel.entity.Hotel;
import com.yatraflow.admin.hotel.repository.HotelRepository;
import com.yatraflow.admin.hotel.repository.projection.HotelAmenitySummary;
import com.yatraflow.exception.ResourceNotFoundException;
import com.yatraflow.search.hotel.document.HotelSearchDocument;
import com.yatraflow.search.hotel.event.HotelIndexEvent;
import com.yatraflow.search.hotel.mapper.HotelSearchMapper;
import com.yatraflow.search.hotel.repository.HotelSearchRepository;
import com.yatraflow.search.hotel.service.HotelSearchIndexService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class HotelSearchIndexServiceImpl implements HotelSearchIndexService {

    private final HotelRepository hotelRepository;
    private final HotelSearchRepository hotelSearchRepository;
    private final HotelSearchMapper hotelSearchMapper;


    /**
     * Creates or updates a hotel's Elasticsearch search document.
     *
     * Required relational data is fetched explicitly.
     * PostgreSQL remains the source of truth.
     */
    @Override
    public void indexHotel(Long hotelId) {

        validateHotelId(hotelId);

        log.debug(
                "Starting hotel indexing. hotelId={}",
                hotelId
        );

        Hotel hotel = hotelRepository.findByIdForSearchIndex(hotelId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Hotel not found with ID: " + hotelId
                ));

        HotelSearchDocument document =
                hotelSearchMapper.toSearchDocument(hotel);

        List<HotelAmenitySummary> amenitySummaries =
                hotelRepository.findAmenitiesByHotelIds(
                        List.of(hotelId)
                );

        Set<com.yatraflow.admin.hotel.enums.HotelAmenity> amenities =
                amenitySummaries.stream()
                        .map(HotelAmenitySummary::getAmenity)
                        .collect(Collectors.toSet());

        document.setAmenities(amenities);

        try {

            hotelSearchRepository.save(document);

            log.info(
                    "Hotel indexed successfully. hotelId={}, documentId={}",
                    hotelId,
                    document.getId()
            );

        } catch (RuntimeException exception) {

            log.error(
                    "Hotel Elasticsearch indexing failed. hotelId={}",
                    hotelId,
                    exception
            );

            throw exception;
        }
    }

    /**
     * Removes a hotel document from Elasticsearch.
     */
    @Override
    public void removeHotel(Long hotelId) {

        validateHotelId(hotelId);

        try {

            hotelSearchRepository.deleteById(
                    hotelId.toString()
            );

            log.info(
                    "Hotel removed from Elasticsearch. hotelId={}",
                    hotelId
            );

        } catch (RuntimeException exception) {

            log.error(
                    "Hotel Elasticsearch removal failed. hotelId={}",
                    hotelId,
                    exception
            );

            throw exception;
        }
    }

    private void validateHotelId(Long hotelId) {

        if (hotelId == null || hotelId <= 0) {
            throw new IllegalArgumentException(
                    "Hotel ID must be a positive value."
            );
        }
    }


}
