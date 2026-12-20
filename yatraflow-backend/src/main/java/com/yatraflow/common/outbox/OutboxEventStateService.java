package com.yatraflow.common.outbox;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;

@Service
@RequiredArgsConstructor
public class OutboxEventStateService {

    private static final int MAX_ATTEMPTS = 5;

    private final OutboxEventRepository repository;


    @Transactional
    public void markProcessed(Long eventId){

        OutboxEvent event = repository.findById(eventId)
                .orElseThrow(() -> new IllegalArgumentException("Outbox event not found: " + eventId));

        event.setStatus(OutboxStatus.PROCESSED);
        event.setProcessedAt(OffsetDateTime.now());
        event.setClaimedAt(null);
        event.setLastError(null);
    }

    public void markFailed(Long eventId, Exception exception) {

        OutboxEvent event = repository.findById(eventId)
                .orElseThrow(() -> new IllegalArgumentException("Outbox event not found: " + eventId));

        int attempts = event.getAttemptCount() + 1;

        event.setAttemptCount(attempts);
        event.setLastError(exception.getMessage());
        event.setClaimedAt(null);

        if(attempts >= MAX_ATTEMPTS)  {

            event.setStatus(OutboxStatus.FAILED);
            return;
        }

        long delayMinutes = Math.min(
                1L << (attempts -1), 60L
        );

        event.setStatus(OutboxStatus.PENDING);
        event.setNextAttemptAt(OffsetDateTime.now().plusMinutes(delayMinutes));
    }
}
