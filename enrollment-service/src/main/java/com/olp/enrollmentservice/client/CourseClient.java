package com.olp.enrollmentservice.client;

import com.olp.common.web.api.ApiResponse;
import com.olp.enrollmentservice.dto.CourseInfo;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "course-service", contextId = "courseClient")
public interface CourseClient {

    @GetMapping("/internal/courses/{id}")
    ApiResponse<CourseInfo> course(@PathVariable("id") Long id);
}
