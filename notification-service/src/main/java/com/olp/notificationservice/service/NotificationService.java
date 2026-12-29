package com.olp.notificationservice.service;

import com.olp.common.web.api.PageResponse;
import com.olp.common.web.exception.AppException;
import com.olp.common.web.security.AuthenticatedUser;
import com.olp.notificationservice.config.AppProperties;
import com.olp.notificationservice.domain.EmailStatus;
import com.olp.notificationservice.domain.Notification;
import com.olp.notificationservice.domain.NotificationType;
import com.olp.notificationservice.dto.NotificationResponse;
import com.olp.notificationservice.repository.NotificationRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;

@Service
public class NotificationService {

    private static final int MAX_PAGE_SIZE = 50;

    private final NotificationRepository repository;
    private final AppProperties props;
    private final Clock clock;

    public NotificationService(NotificationRepository repository, AppProperties props, Clock clock) {
        this.repository = repository;
        this.props = props;
        this.clock = clock;
    }

    /**
     * Tạo thông báo từ sự kiện. Trả về false nếu (eventId, userId) đã tồn tại (sự kiện giao trùng).
     * Email chỉ xếp hàng (PENDING) khi được bật; việc gửi thật do EmailDispatchJob làm có retry.
     */
    @Transactional
    public boolean create(String eventId, Long userId, NotificationType type, String title, String message,
                          Long courseId, boolean sendEmail) {
        if (repository.existsByEventIdAndUserId(eventId, userId)) {
            return false;
        }
        Instant now = clock.instant();
        Notification n = new Notification();
        n.setEventId(eventId);
        n.setUserId(userId);
        n.setType(type);
        n.setTitle(truncate(title, 200));
        n.setMessage(truncate(message, 1000));
        n.setCourseId(courseId);
        n.setCreatedAt(now);
        if (sendEmail && props.isEnabled()) {
            n.setEmailStatus(EmailStatus.PENDING);
            n.setNextRetryAt(now);
        }
        repository.save(n);
        return true;
    }

    @Transactional(readOnly = true)
    public PageResponse<NotificationResponse> mine(AuthenticatedUser user, boolean unreadOnly, int page, int size) {
        Pageable pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), MAX_PAGE_SIZE),
                Sort.by(Sort.Direction.DESC, "id"));
        var result = unreadOnly ? repository.findByUserIdAndReadAtIsNull(user.id(), pageable)
                : repository.findByUserId(user.id(), pageable);
        return PageResponse.of(result, NotificationResponse::from);
    }

    @Transactional(readOnly = true)
    public long unreadCount(AuthenticatedUser user) {
        return repository.countByUserIdAndReadAtIsNull(user.id());
    }

    @Transactional
    public NotificationResponse markRead(AuthenticatedUser user, Long id) {
        Notification n = repository.findById(id).filter(x -> x.getUserId().equals(user.id()))
                .orElseThrow(() -> AppException.notFound("Thông báo", id));
        if (n.getReadAt() == null) {
            n.setReadAt(clock.instant());
            repository.save(n);
        }
        return NotificationResponse.from(n);
    }

    @Transactional
    public int markAllRead(AuthenticatedUser user) {
        return repository.markAllRead(user.id(), clock.instant());
    }

    private static String truncate(String s, int max) {
        return s.length() <= max ? s : s.substring(0, max);
    }
}
