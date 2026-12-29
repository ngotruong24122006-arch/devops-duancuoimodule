package com.olp.enrollmentservice.controller;

import com.olp.common.web.api.ApiResponse;
import com.olp.common.web.api.PageResponse;
import com.olp.common.web.security.AuthenticatedUser;
import com.olp.enrollmentservice.domain.EnrollmentStatus;
import com.olp.enrollmentservice.dto.EnrollRequest;
import com.olp.enrollmentservice.dto.EnrollmentCheckResponse;
import com.olp.enrollmentservice.dto.EnrollmentResponse;
import com.olp.enrollmentservice.service.EnrollmentService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/enrollments")
public class EnrollmentController {

    private final EnrollmentService service;

    public EnrollmentController(EnrollmentService service) {
        this.service = service;
    }

    @PostMapping
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<ApiResponse<EnrollmentResponse>> enroll(@Valid @RequestBody EnrollRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.created(service.enroll(AuthenticatedUser.current(), req.courseId())));
    }

    @GetMapping("/my")
    @PreAuthorize("hasRole('STUDENT')")
    public ApiResponse<PageResponse<EnrollmentResponse>> mine(@RequestParam(required = false) EnrollmentStatus status,
                                                              @RequestParam(defaultValue = "0") int page,
                                                              @RequestParam(defaultValue = "20") int size) {
        return ApiResponse.ok(service.mine(AuthenticatedUser.current(), status, page, size));
    }

    @GetMapping("/check")
    @PreAuthorize("hasRole('STUDENT')")
    public ApiResponse<EnrollmentCheckResponse> check(@RequestParam Long courseId) {
        return ApiResponse.ok(service.check(AuthenticatedUser.current(), courseId));
    }

    @PostMapping("/{id:\\d+}/cancel")
    @PreAuthorize("hasRole('STUDENT')")
    public ApiResponse<EnrollmentResponse> cancel(@PathVariable Long id) {
        return ApiResponse.ok(service.cancel(AuthenticatedUser.current(), id), "Đã hủy ghi danh");
    }

    @GetMapping("/course/{courseId:\\d+}")
    @PreAuthorize("hasAnyRole('INSTRUCTOR','ADMIN')")
    public ApiResponse<PageResponse<EnrollmentResponse>> forCourse(@PathVariable Long courseId,
                                                                   @RequestParam(defaultValue = "0") int page,
                                                                   @RequestParam(defaultValue = "20") int size) {
        return ApiResponse.ok(service.forCourse(AuthenticatedUser.current(), courseId, page, size));
    }
}
