package com.yatraflow.search.hotel.service;

import com.yatraflow.admin.hotel.entity.Hotel;
import com.yatraflow.admin.hotel.enums.HotelAmenity;
import com.yatraflow.admin.hotel.repository.HotelRepository;
import com.yatraflow.admin.hotel.repository.projection.HotelAmenitySummary;
import com.yatraflow.search.hotel.document.HotelSearchDocument;
import com.yatraflow.search.hotel.mapper.HotelSearchMapper;
import com.yatraflow.search.hotel.repository.HotelSearchRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Slice;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Slf4j
@Service
@RequiredArgsConstructor
public class HotelBulkReindexServiceImpl implements HotelBulkReindexService {

    private static final int BATCH_SIZE = 100;

    private final HotelRepository hotelRepository;
    private final HotelSearchRepository hotelSearchRepository;
    private final HotelSearchMapper hotelSearchMapper;

    @Override
    public long reindexAllHotels() {

        log.info("Starting hotel bulk reindexing.");

        int pageNumber = 0;
        long totalIndexed = 0;

        while (true) {

            Slice<Long> hotelIdSlice = hotelRepository.findHotelIdsForReindexing(
                    PageRequest.of(pageNumber, BATCH_SIZE)
            );

            List<Long> hotelIds = hotelIdSlice.getContent();

            if (hotelIds.isEmpty()) {
                break;
            }

            List<Hotel> hotels =
                    hotelRepository.findAllByIdIn(hotelIds);

            List<HotelAmenitySummary> amenitySummaries =
                    hotelRepository.findAmenitiesByHotelIds(hotelIds);

            Map<Long, Set<HotelAmenity>> amenitiesByHotelId = new HashMap<>();

            for (HotelAmenitySummary summary : amenitySummaries) {
                amenitiesByHotelId
                        .computeIfAbsent(summary.getHotelId(), id -> new HashSet<>())
                        .add(summary.getAmenity());
            }

            List<HotelSearchDocument> documents = new ArrayList<>();

            for (Hotel hotel : hotels) {

                HotelSearchDocument document =
                        hotelSearchMapper.toSearchDocument(hotel);

                document.setAmenities(
                        amenitiesByHotelId.getOrDefault(
                                hotel.getId(),
                                Set.of()
                        )
                );

                documents.add(document);
            }

            hotelSearchRepository.saveAll(documents);

            totalIndexed += documents.size();

            log.info(
                    "Hotel reindexing batch completed. batch={}, indexed={}, totalIndexed={}",
                    pageNumber + 1,
                    documents.size(),
                    totalIndexed
            );

            if (!hotelIdSlice.hasNext()) {
                break;
            }

            pageNumber++;
        }

        log.info(
                "Hotel bulk reindexing completed. totalIndexed={}",
                totalIndexed
        );

        return totalIndexed;
    }
}