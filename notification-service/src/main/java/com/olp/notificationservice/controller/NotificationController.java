package com.olp.notificationservice.controller;

import com.olp.common.web.api.ApiResponse;
import com.olp.common.web.api.PageResponse;
import com.olp.common.web.security.AuthenticatedUser;
import com.olp.notificationservice.dto.NotificationResponse;
import com.olp.notificationservice.service.NotificationService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

    private final NotificationService service;

    public NotificationController(NotificationService service) {
        this.service = service;
    }

    @GetMapping("/me")
    public ApiResponse<PageResponse<NotificationResponse>> mine(@RequestParam(defaultValue = "false") boolean unreadOnly,
                                                                @RequestParam(defaultValue = "0") int page,
                                                                @RequestParam(defaultValue = "20") int size) {
        return ApiResponse.ok(service.mine(AuthenticatedUser.current(), unreadOnly, page, size));
    }

    @GetMapping("/unread-count")
    public ApiResponse<Map<String, Long>> unreadCount() {
        return ApiResponse.ok(Map.of("unread", service.unreadCount(AuthenticatedUser.current())));
    }

    @PostMapping("/{id:\\d+}/read")
    public ApiResponse<NotificationResponse> read(@PathVariable Long id) {
        return ApiResponse.ok(service.markRead(AuthenticatedUser.current(), id));
    }

    @PostMapping("/read-all")
    public ApiResponse<Map<String, Integer>> readAll() {
        return ApiResponse.ok(Map.of("updated", service.markAllRead(AuthenticatedUser.current())));
    }
}
