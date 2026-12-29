package com.olp.progressservice.controller;

import com.olp.common.web.api.ApiResponse;
import com.olp.common.web.api.PageResponse;
import com.olp.common.web.security.AuthenticatedUser;
import com.olp.progressservice.dto.CourseProgressResponse;
import com.olp.progressservice.dto.HistoryResponse;
import com.olp.progressservice.service.ProgressService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/progress")
@PreAuthorize("hasRole('STUDENT')")
public class ProgressController {

    private final ProgressService service;

    public ProgressController(ProgressService service) {
        this.service = service;
    }

    @PostMapping("/lessons/{lessonId:\\d+}/view")
    public ApiResponse<CourseProgressResponse> view(@PathVariable Long lessonId) {
        return ApiResponse.ok(service.view(AuthenticatedUser.current(), lessonId));
    }

    @PostMapping("/lessons/{lessonId:\\d+}/complete")
    public ApiResponse<CourseProgressResponse> complete(@PathVariable Long lessonId) {
        return ApiResponse.ok(service.complete(AuthenticatedUser.current(), lessonId), "Đã hoàn thành bài học");
    }

    @GetMapping("/courses/{courseId:\\d+}")
    public ApiResponse<CourseProgressResponse> course(@PathVariable Long courseId) {
        return ApiResponse.ok(service.forCourse(AuthenticatedUser.current(), courseId));
    }

    @GetMapping("/my")
    public ApiResponse<PageResponse<CourseProgressResponse>> mine(@RequestParam(defaultValue = "0") int page,
                                                                  @RequestParam(defaultValue = "20") int size) {
        return ApiResponse.ok(service.mine(AuthenticatedUser.current(), page, size));
    }

    @GetMapping("/history")
    public ApiResponse<PageResponse<HistoryResponse>> history(@RequestParam(required = false) Long courseId,
                                                              @RequestParam(defaultValue = "0") int page,
                                                              @RequestParam(defaultValue = "20") int size) {
        return ApiResponse.ok(service.history(AuthenticatedUser.current(), courseId, page, size));
    }
}
