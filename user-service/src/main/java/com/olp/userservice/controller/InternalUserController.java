package com.olp.userservice.controller;

import com.olp.userservice.dto.response.ApiResponse;
import com.olp.userservice.dto.response.UserContactResponse;
import com.olp.userservice.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Chỉ service nội bộ gọi (role SERVICE); gateway không cho phép đường dẫn /internal/**. */
@RestController
@RequiredArgsConstructor
@RequestMapping("/internal/users")
public class InternalUserController {

    private final UserService userService;

    @GetMapping("/{id}/contact")
    public ResponseEntity<ApiResponse<UserContactResponse>> contact(@PathVariable Long id) {
        return ApiResponse.ok("OK", userService.contact(id));
    }
}
