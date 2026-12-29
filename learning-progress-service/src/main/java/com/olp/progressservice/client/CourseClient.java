package com.olp.progressservice.client;

import com.olp.common.web.api.ApiResponse;
import com.olp.progressservice.dto.CourseInfo;
import com.olp.progressservice.dto.LessonRef;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "course-service", contextId = "courseClient")
public interface CourseClient {

    @GetMapping("/internal/courses/{id}")
    ApiResponse<CourseInfo> course(@PathVariable("id") Long id);

    @GetMapping("/internal/lessons/{id}")
    ApiResponse<LessonRef> lesson(@PathVariable("id") Long id);
}
