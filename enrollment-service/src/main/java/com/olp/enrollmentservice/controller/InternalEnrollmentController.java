package com.olp.enrollmentservice.controller;

import com.olp.common.web.api.ApiResponse;
import com.olp.enrollmentservice.dto.AccessResponse;
import com.olp.enrollmentservice.service.EnrollmentService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/internal/enrollments")
public class InternalEnrollmentController {

    private final EnrollmentService service;

    public InternalEnrollmentController(EnrollmentService service) {
        this.service = service;
    }

    @GetMapping("/access")
    public ApiResponse<AccessResponse> access(@RequestParam Long studentId, @RequestParam Long courseId) {
        return ApiResponse.ok(service.access(studentId, courseId));
    }
}
