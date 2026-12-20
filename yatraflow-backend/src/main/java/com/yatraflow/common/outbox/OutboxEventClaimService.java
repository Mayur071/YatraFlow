package com.yatraflow.common.outbox;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class OutboxEventClaimService {

    private final OutboxEventRepository outboxEventRepository;

    @Transactional
    public List<Long> claimNextBatch(int batchSize) {

        if (batchSize <= 0) {
            throw new IllegalArgumentException(
                    "Batch size must be greater than zero."
            );
        }

        List<OutboxEvent> events =
                outboxEventRepository.findNextBatchForProcessing(batchSize);

        if (events.isEmpty()) {
            return List.of();
        }

        OffsetDateTime claimedAt = OffsetDateTime.now();

        for (OutboxEvent event : events) {
            event.setStatus(OutboxStatus.PROCESSING);
            event.setClaimedAt(claimedAt);
        }

        outboxEventRepository.saveAll(events);

        return events.stream()
                .map(OutboxEvent::getId)
                .toList();
    }
}