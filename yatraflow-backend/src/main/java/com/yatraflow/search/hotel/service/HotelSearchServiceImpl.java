
package com.yatraflow.search.hotel.service;

import com.yatraflow.search.hotel.document.HotelSearchDocument;
import com.yatraflow.search.hotel.dto.HotelSearchCriteria;
import co.elastic.clients.elasticsearch._types.FieldValue;
import co.elastic.clients.elasticsearch._types.query_dsl.BoolQuery;
import co.elastic.clients.elasticsearch._types.query_dsl.Query;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.elasticsearch.client.elc.NativeQuery;
import org.springframework.data.elasticsearch.core.ElasticsearchOperations;
import org.springframework.data.elasticsearch.core.SearchHits;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.List;

@Service
@RequiredArgsConstructor
public class HotelSearchServiceImpl implements HotelSearchService {

    private final ElasticsearchOperations elasticsearchOperations;

    @Override
    public Page<HotelSearchDocument> searchHotels(
            HotelSearchCriteria criteria,
            org.springframework.data.domain.Pageable pageable) {

        BoolQuery.Builder boolQuery = new BoolQuery.Builder();

        // Only active hotels
        boolQuery.filter(f -> f.term(t -> t
                .field("active")
                .value(true)));

        // Only active locations
        boolQuery.filter(f -> f.term(t -> t
                .field("locationActive")
                .value(true)));

        // Only approved/active hotels
        boolQuery.filter(f -> f.term(t -> t
                .field("status")
                .value("ACTIVE")));

        // Destination search
        if (StringUtils.hasText(criteria.getDestination())) {
            boolQuery.must(m -> m.multiMatch(mm -> mm
                    .query(criteria.getDestination())
                    .fields(
                            "name",
                            "locationName",
                            "locationDisplayName",
                            "state",
                            "country",
                            "address"
                    )));
        }

        // Location filter
        if (criteria.getLocationId() != null) {
            boolQuery.filter(f -> f.term(t -> t
                    .field("locationId")
                    .value(criteria.getLocationId())));
        }

        // Category filter
        if (criteria.getCategory() != null) {
            boolQuery.filter(f -> f.term(t -> t
                    .field("category")
                    .value(criteria.getCategory().name())));
        }

        // Minimum star rating
        if (criteria.getMinStarRating() != null) {
            boolQuery.filter(f -> f.range(r -> r
                    .number(n -> n
                            .field("starRating")
                            .gte(criteria.getMinStarRating().doubleValue()))));
        }

        // Maximum star rating
        if (criteria.getMaxStarRating() != null) {
            boolQuery.filter(f -> f.range(r -> r
                    .number(n -> n
                            .field("starRating")
                            .lte(criteria.getMaxStarRating().doubleValue()))));
        }

        // All selected amenities must match
        if (criteria.getAmenities() != null) {
            criteria.getAmenities().forEach(amenity ->
                    boolQuery.filter(f -> f.term(t -> t
                            .field("amenities")
                            .value(amenity.name())))
            );
        }

        Query query = Query.of(q -> q.bool(boolQuery.build()));

        NativeQuery searchQuery = NativeQuery.builder()
                .withQuery(query)
                .withPageable(pageable)
                .build();

        SearchHits<HotelSearchDocument> searchHits =
                elasticsearchOperations.search(
                        searchQuery,
                        HotelSearchDocument.class
                );

        List<HotelSearchDocument> results = searchHits.getSearchHits()
                .stream()
                .map(hit -> hit.getContent())
                .toList();

        return new PageImpl<>(
                results,
                pageable,
                searchHits.getTotalHits()
        );
    }
}
