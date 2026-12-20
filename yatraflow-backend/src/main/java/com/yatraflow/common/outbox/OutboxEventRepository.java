package com.yatraflow.common.outbox;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface OutboxEventRepository
        extends JpaRepository<OutboxEvent, Long> {


    @Query(value = """
            SELECT *
            FROM outbox_events
            WHERE
                (
                    status = 'PENDING'
                    AND next_attempt_at <= CURRENT_TIMESTAMP
                )
                OR
                (
                    status = 'PROCESSING'
                    AND claimed_at <= CURRENT_TIMESTAMP - INTERVAL '5 minutes'
                )
            ORDER BY id ASC
            LIMIT :batchSize
            FOR UPDATE SKIP LOCKED
            """, nativeQuery = true)
    List<OutboxEvent> findNextBatchForProcessing(
            @Param("batchSize") int batchSize
    );
}