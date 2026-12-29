package com.olp.progressservice.client;

import com.olp.common.web.api.ApiResponse;
import com.olp.progressservice.dto.AccessResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

@FeignClient(name = "enrollment-service", contextId = "enrollmentClient")
public interface EnrollmentClient {

    @GetMapping("/internal/enrollments/access")
    ApiResponse<AccessResponse> access(@RequestParam("studentId") Long studentId,
                                       @RequestParam("courseId") Long courseId);
}
