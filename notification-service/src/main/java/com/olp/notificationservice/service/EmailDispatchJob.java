package com.olp.notificationservice.service;

import com.olp.common.web.api.ApiResponse;
import com.olp.common.web.exception.AppException;
import com.olp.notificationservice.client.UserClient;
import com.olp.notificationservice.config.AppProperties;
import com.olp.notificationservice.domain.EmailStatus;
import com.olp.notificationservice.domain.Notification;
import com.olp.notificationservice.dto.UserContact;
import com.olp.notificationservice.repository.NotificationRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.List;

/**
 * Gửi các email đang PENDING và đến hạn. Thất bại thì lùi theo cấp số nhân; quá số lần cho phép thì FAILED.
 * Không ghi địa chỉ email hay nội dung thư ra log.
 */
@Component
public class EmailDispatchJob {

    private static final Logger log = LoggerFactory.getLogger(EmailDispatchJob.class);
    private static final int BATCH = 20;

    private final NotificationRepository repository;
    private final UserClient userClient;
    private final EmailSender sender;
    private final AppProperties props;
    private final Clock clock;

    public EmailDispatchJob(NotificationRepository repository, UserClient userClient, EmailSender sender,
                            AppProperties props, Clock clock) {
        this.repository = repository;
        this.userClient = userClient;
        this.sender = sender;
        this.props = props;
        this.clock = clock;
    }

    @Scheduled(fixedDelayString = "${app.mail.poll-interval:PT10S}", initialDelayString = "PT20S")
    @Transactional
    public void dispatchDue() {
        if (!props.isEnabled()) {
            return;
        }
        List<Notification> due = repository.lockDueEmails(clock.instant(), BATCH);
        for (Notification n : due) {
            dispatch(n);
        }
    }

    void dispatch(Notification n) {
        Instant now = clock.instant();
        try {
            ApiResponse<UserContact> response = userClient.contact(n.getUserId());
            UserContact contact = response == null ? null : response.data();
            if (contact == null || contact.email() == null || contact.email().isBlank()) {
                fail(n, "Không có email người nhận", true);
                return;
            }
            sender.send(contact.email(), n.getTitle(), n.getMessage());
            n.setEmailStatus(EmailStatus.SENT);
            n.setEmailSentAt(now);
            n.setNextRetryAt(null);
            n.setLastError(null);
        } catch (AppException e) {
            // 4xx từ user-service (vd. người dùng không tồn tại) thì thử lại cũng vô ích
            boolean permanent = e.getStatus().is4xxClientError();
            fail(n, e.getClass().getSimpleName() + ": " + e.getMessage(), permanent);
        } catch (RuntimeException e) {
            fail(n, e.getClass().getSimpleName(), false);
        }
    }

    private void fail(Notification n, String error, boolean permanent) {
        int attempts = n.getEmailAttempts() + 1;
        n.setEmailAttempts(attempts);
        n.setLastError(error.length() > 300 ? error.substring(0, 300) : error);
        if (permanent || attempts >= props.getMaxAttempts()) {
            n.setEmailStatus(EmailStatus.FAILED);
            n.setNextRetryAt(null);
            log.warn("Email của notification {} thất bại vĩnh viễn sau {} lần", n.getId(), attempts);
        } else {
            n.setNextRetryAt(clock.instant().plus(
                    EmailRetryPolicy.delayAfter(attempts, props.getBaseDelay(), props.getMaxDelay())));
            log.info("Email của notification {} sẽ thử lại (lần {})", n.getId(), attempts);
        }
    }
}
