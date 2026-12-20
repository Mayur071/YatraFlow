package com.yatraflow.common.outbox;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class OutboxEventPublisher {

    private static final String HOTEL_AGGREGATE = "HOTEL";

    private final OutboxEventRepository outboxEventRepository;

    @Transactional(propagation = Propagation.MANDATORY)
    public void publishHotelIndexEvent(Long hotelId) {
        publishHotelEvent(hotelId, OutboxEventType.INDEX);
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void publishHotelDeleteEvent(Long hotelId) {
        publishHotelEvent(hotelId, OutboxEventType.DELETE);
    }

    private void publishHotelEvent(
            Long hotelId,
            OutboxEventType eventType
    ) {
        if (hotelId == null || hotelId <= 0) {
            throw new IllegalArgumentException(
                    "Hotel ID must be a positive value."
            );
        }

        OutboxEvent event = OutboxEvent.builder()
                .aggregateType(HOTEL_AGGREGATE)
                .aggregateId(hotelId.toString())
                .eventType(eventType)
                .status(OutboxStatus.PENDING)
                .attemptCount(0)
                .build();

        outboxEventRepository.save(event);
    }
}