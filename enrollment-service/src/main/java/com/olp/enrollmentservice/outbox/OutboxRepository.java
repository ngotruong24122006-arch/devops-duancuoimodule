package com.olp.enrollmentservice.outbox;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;

public interface OutboxRepository extends JpaRepository<OutboxEvent, Long> {

    /** SKIP LOCKED: nhiều instance cùng chạy publisher mà không gửi trùng. */
    @Query(value = "select * from outbox_events where published_at is null order by id limit :batch for update skip locked",
            nativeQuery = true)
    List<OutboxEvent> lockPending(@Param("batch") int batch);

    @Modifying
    @Query("delete from OutboxEvent e where e.publishedAt is not null and e.publishedAt < :cutoff")
    int deletePublishedBefore(@Param("cutoff") Instant cutoff);
}
