package com.olp.notificationservice.service;

/** Cổng gửi email, tách khỏi JavaMailSender để dễ thay thế và kiểm thử. */
public interface EmailSender {

    /** @throws RuntimeException khi gửi thất bại (job sẽ lên lịch thử lại) */
    void send(String to, String subject, String body);
}
