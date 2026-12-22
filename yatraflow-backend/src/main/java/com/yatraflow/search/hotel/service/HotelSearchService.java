package com.yatraflow.search.hotel.service;

import com.yatraflow.search.hotel.document.HotelSearchDocument;
import com.yatraflow.search.hotel.dto.HotelSearchCriteria;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface HotelSearchService {

    Page<HotelSearchDocument> searchHotels(
            HotelSearchCriteria criteria,
            Pageable pageable
    );
}