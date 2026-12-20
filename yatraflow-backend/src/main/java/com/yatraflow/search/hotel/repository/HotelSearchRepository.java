package com.yatraflow.search.hotel.repository;

import com.yatraflow.search.hotel.document.HotelSearchDocument;
import org.springframework.data.elasticsearch.repository.ElasticsearchRepository;

public interface HotelSearchRepository  extends ElasticsearchRepository<HotelSearchDocument, String> {


}
