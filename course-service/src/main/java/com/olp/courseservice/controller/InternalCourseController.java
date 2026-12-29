package com.olp.courseservice.controller;

import com.olp.common.web.api.ApiResponse;
import com.olp.courseservice.dto.CourseInternalResponse;
import com.olp.courseservice.dto.LessonRefResponse;
import com.olp.courseservice.service.CourseService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Chỉ service nội bộ (role SERVICE) gọi; gateway không route /internal/**. */
@RestController
@RequestMapping("/internal")
public class InternalCourseController {

    private final CourseService courses;

    public InternalCourseController(CourseService courses) {
        this.courses = courses;
    }

    @GetMapping("/courses/{id}")
    public ApiResponse<CourseInternalResponse> course(@PathVariable Long id) {
        return ApiResponse.ok(courses.internalCourse(id));
    }

    @GetMapping("/courses/{id}/lessons")
    public ApiResponse<List<LessonRefResponse>> lessons(@PathVariable Long id) {
        return ApiResponse.ok(courses.internalLessons(id));
    }

    @GetMapping("/lessons/{id}")
    public ApiResponse<LessonRefResponse> lesson(@PathVariable Long id) {
        return ApiResponse.ok(courses.internalLesson(id));
    }
}
