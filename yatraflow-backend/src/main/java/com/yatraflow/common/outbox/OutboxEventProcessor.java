package com.yatraflow.common.outbox;

import com.yatraflow.search.hotel.service.HotelSearchIndexService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class OutboxEventProcessor {

    private static final int BATCH_SIZE = 20;

    private final OutboxEventClaimService claimService;
    private final OutboxEventRepository repository;
    private final OutboxEventStateService stateService;
    private final HotelSearchIndexService hotelSearchIndexService;

    @Scheduled(fixedDelayString = "${yatraflow.outbox.poll-interval:5000}")
    public void processPendingEvents() {

        List<Long> eventIds = claimService.claimNextBatch(BATCH_SIZE);

        for (Long eventId : eventIds) {
            processEvent(eventId);
        }
    }

    private void processEvent(Long eventId) {

        try {
            OutboxEvent event = repository.findById(eventId)
                    .orElseThrow(() -> new IllegalStateException(
                            "Outbox event not found: " + eventId
                    ));

            if (!"HOTEL".equals(event.getAggregateType())) {
                throw new IllegalArgumentException(
                        "Unsupported aggregate type: " + event.getAggregateType()
                );
            }

            Long hotelId = Long.parseLong(event.getAggregateId());

            switch (event.getEventType()) {
                case INDEX -> hotelSearchIndexService.indexHotel(hotelId);
                case DELETE -> hotelSearchIndexService.removeHotel(hotelId);
            }

            stateService.markProcessed(eventId);

            log.info("Outbox event processed successfully. eventId={}", eventId);

        } catch (Exception exception) {

            log.error("Outbox event processing failed. eventId={}", eventId, exception);

            try {
                stateService.markFailed(eventId, exception);
            } catch (Exception stateException) {
                log.error(
                        "Could not update failed outbox event state. eventId={}",
                        eventId,
                        stateException
                );
            }
        }
    }
}