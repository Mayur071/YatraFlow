package com.yatraflow.search.hotel.event;

import com.yatraflow.search.hotel.service.HotelSearchIndexService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Slf4j
@RequiredArgsConstructor
@Component
public class HotelIndexEventListener {

    private final HotelSearchIndexService hotelSearchIndexService;

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void  handleHotelIndexEvent(HotelIndexEvent event){


        if(event == null || event.hotelId() == null || event.operation() == null){

            log.error("Invalid hotel indexing event received");
            return;
        }

        try{

            switch (event.operation()) {

                case INDEX -> hotelSearchIndexService.indexHotel(event.hotelId());

                case DELETE -> hotelSearchIndexService.removeHotel(event.hotelId());
            }
        } catch (Exception exception) {

            log.error(
                    "Hotel Elasticsearch synchronization failed. hotelId={}, operation={}. "
                            + "A retry/reconciliation mechanism is required.",
                    event.hotelId(),
                    event.operation(),
                    exception

            );
        }
    }
}
