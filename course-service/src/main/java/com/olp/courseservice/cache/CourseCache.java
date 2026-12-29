package com.olp.courseservice.cache;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.olp.courseservice.dto.CategoryResponse;
import com.olp.courseservice.dto.CourseResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.List;
import java.util.Optional;

/**
 * Cache Redis cho dữ liệu đọc nhiều (chi tiết khóa học đã PUBLISHED, danh sách danh mục).
 * Lưu JSON thủ công bằng ObjectMapper (không dùng serializer generic) để tránh lỗi record/list bất biến.
 * Redis lỗi thì coi như cache miss - tuyệt đối không làm hỏng request.
 */
@Component
public class CourseCache {

    private static final Logger log = LoggerFactory.getLogger(CourseCache.class);
    static final String COURSE_PREFIX = "olp:course:";
    static final String CATEGORIES_KEY = "olp:categories";

    private final StringRedisTemplate redis;
    private final ObjectMapper mapper;
    private final Duration ttl;

    public CourseCache(StringRedisTemplate redis, ObjectMapper mapper,
                       @Value("${app.cache.ttl:PT10M}") Duration ttl) {
        this.redis = redis;
        this.mapper = mapper;
        this.ttl = ttl;
    }

    public Optional<CourseResponse> getCourse(Long id) {
        return read(COURSE_PREFIX + id, CourseResponse.class);
    }

    public void putCourse(CourseResponse course) {
        write(COURSE_PREFIX + course.id(), course);
    }

    public void evictCourse(Long id) {
        delete(COURSE_PREFIX + id);
    }

    public Optional<List<CategoryResponse>> getCategories() {
        try {
            String json = redis.opsForValue().get(CATEGORIES_KEY);
            if (json == null) {
                return Optional.empty();
            }
            return Optional.of(mapper.readValue(json,
                    mapper.getTypeFactory().constructCollectionType(List.class, CategoryResponse.class)));
        } catch (Exception e) {
            log.warn("Đọc cache danh mục lỗi: {}", e.toString());
            return Optional.empty();
        }
    }

    public void putCategories(List<CategoryResponse> categories) {
        write(CATEGORIES_KEY, categories);
    }

    public void evictCategories() {
        delete(CATEGORIES_KEY);
    }

    private <T> Optional<T> read(String key, Class<T> type) {
        try {
            String json = redis.opsForValue().get(key);
            return json == null ? Optional.empty() : Optional.of(mapper.readValue(json, type));
        } catch (Exception e) {
            log.warn("Đọc cache {} lỗi: {}", key, e.toString());
            return Optional.empty();
        }
    }

    private void write(String key, Object value) {
        try {
            redis.opsForValue().set(key, mapper.writeValueAsString(value), ttl);
        } catch (Exception e) {
            log.warn("Ghi cache {} lỗi: {}", key, e.toString());
        }
    }

    private void delete(String key) {
        try {
            redis.delete(key);
        } catch (Exception e) {
            log.warn("Xóa cache {} lỗi: {}", key, e.toString());
        }
    }
}
