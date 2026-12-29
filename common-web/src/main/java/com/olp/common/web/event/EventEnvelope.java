package com.olp.common.web.event;

import com.fasterxml.jackson.databind.JsonNode;

import java.time.Instant;

/**
 * Phong bì chung cho mọi sự kiện Kafka: {eventId, eventType, occurredAt, correlationId, data}.
 * eventId dùng để consumer khử trùng lặp (idempotency).
 */
public record EventEnvelope(String eventId, String eventType, Instant occurredAt, String correlationId,
                            JsonNode data) {
}
