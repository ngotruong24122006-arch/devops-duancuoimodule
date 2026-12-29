package com.olp.common.web.event;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

/** Đọc phong bì sự kiện và payload; ném IllegalArgumentException khi dữ liệu hỏng (poison message). */
public final class EventReader {

    private EventReader() {
    }

    public static EventEnvelope envelope(ObjectMapper mapper, String json) {
        try {
            EventEnvelope envelope = mapper.readValue(json, EventEnvelope.class);
            if (envelope.eventId() == null || envelope.eventId().isBlank() || envelope.data() == null) {
                throw new IllegalArgumentException("Sự kiện thiếu eventId hoặc data");
            }
            return envelope;
        } catch (JsonProcessingException e) {
            throw new IllegalArgumentException("Sự kiện không phải JSON hợp lệ", e);
        }
    }

    public static <T> T data(ObjectMapper mapper, EventEnvelope envelope, Class<T> type) {
        try {
            return mapper.treeToValue(envelope.data(), type);
        } catch (JsonProcessingException e) {
            throw new IllegalArgumentException("Payload sự kiện sai định dạng", e);
        }
    }
}
