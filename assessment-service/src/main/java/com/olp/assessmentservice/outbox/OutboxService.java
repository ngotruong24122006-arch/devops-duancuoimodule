package com.olp.assessmentservice.outbox;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.olp.common.web.correlation.CorrelationId;
import com.olp.common.web.event.EventEnvelope;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.util.UUID;

@Service
public class OutboxService {

    private final OutboxRepository repository;
    private final ObjectMapper mapper;
    private final Clock clock;

    public OutboxService(OutboxRepository repository, ObjectMapper mapper, Clock clock) {
        this.repository = repository;
        this.mapper = mapper;
        this.clock = clock;
    }

    /** Phải gọi trong transaction nghiệp vụ đang mở (MANDATORY) để sự kiện và dữ liệu cùng commit/rollback. */
    @Transactional(propagation = Propagation.MANDATORY)
    public void enqueue(String topic, String key, String eventType, Object data) {
        EventEnvelope envelope = new EventEnvelope(UUID.randomUUID().toString(), eventType, clock.instant(),
                CorrelationId.current(), mapper.valueToTree(data));
        OutboxEvent event = new OutboxEvent();
        event.setEventId(envelope.eventId());
        event.setTopic(topic);
        event.setEventKey(key);
        try {
            event.setPayload(mapper.writeValueAsString(envelope));
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Không serialize được sự kiện " + eventType, e);
        }
        event.setCreatedAt(clock.instant());
        repository.save(event);
    }
}
