package com.olp.courseservice.controller;

import com.olp.common.web.api.ApiResponse;
import com.olp.common.web.api.PageResponse;
import com.olp.common.web.security.AuthenticatedUser;
import com.olp.courseservice.dto.CourseRequest;
import com.olp.courseservice.dto.CourseResponse;
import com.olp.courseservice.dto.CurriculumResponse;
import com.olp.courseservice.dto.SectionRequest;
import com.olp.courseservice.dto.SectionResponse;
import com.olp.courseservice.service.ContentService;
import com.olp.courseservice.service.CourseService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/courses")
public class CourseController {

    private final CourseService courses;
    private final ContentService content;

    public CourseController(CourseService courses, ContentService content) {
        this.courses = courses;
        this.content = content;
    }

    @GetMapping
    public ApiResponse<PageResponse<CourseResponse>> search(@RequestParam(required = false) String q,
                                                            @RequestParam(required = false) Long categoryId,
                                                            @RequestParam(defaultValue = "0") int page,
                                                            @RequestParam(defaultValue = "20") int size) {
        return ApiResponse.ok(courses.search(q, categoryId, page, size));
    }

    @GetMapping("/mine")
    @PreAuthorize("hasAnyRole('INSTRUCTOR','ADMIN')")
    public ApiResponse<PageResponse<CourseResponse>> mine(@RequestParam(defaultValue = "0") int page,
                                                          @RequestParam(defaultValue = "20") int size) {
        return ApiResponse.ok(courses.mine(AuthenticatedUser.current(), page, size));
    }

    @GetMapping("/{id:\\d+}")
    public ApiResponse<CourseResponse> get(@PathVariable Long id) {
        return ApiResponse.ok(courses.get(id, AuthenticatedUser.currentOptional().orElse(null)));
    }

    @GetMapping("/{id:\\d+}/curriculum")
    public ApiResponse<CurriculumResponse> curriculum(@PathVariable Long id) {
        return ApiResponse.ok(courses.curriculum(id, AuthenticatedUser.currentOptional().orElse(null)));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('INSTRUCTOR','ADMIN')")
    public ResponseEntity<ApiResponse<CourseResponse>> create(@Valid @RequestBody CourseRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.created(courses.create(AuthenticatedUser.current(), req)));
    }

    @PutMapping("/{id:\\d+}")
    @PreAuthorize("hasAnyRole('INSTRUCTOR','ADMIN')")
    public ApiResponse<CourseResponse> update(@PathVariable Long id, @Valid @RequestBody CourseRequest req) {
        return ApiResponse.ok(courses.update(AuthenticatedUser.current(), id, req));
    }

    @DeleteMapping("/{id:\\d+}")
    @PreAuthorize("hasAnyRole('INSTRUCTOR','ADMIN')")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        courses.delete(AuthenticatedUser.current(), id);
        return ApiResponse.noData("Đã xóa khóa học");
    }

    @PostMapping("/{id:\\d+}/publish")
    @PreAuthorize("hasAnyRole('INSTRUCTOR','ADMIN')")
    public ApiResponse<CourseResponse> publish(@PathVariable Long id) {
        return ApiResponse.ok(courses.publish(AuthenticatedUser.current(), id), "Đã xuất bản khóa học");
    }

    @PostMapping("/{id:\\d+}/archive")
    @PreAuthorize("hasAnyRole('INSTRUCTOR','ADMIN')")
    public ApiResponse<CourseResponse> archive(@PathVariable Long id) {
        return ApiResponse.ok(courses.archive(AuthenticatedUser.current(), id), "Đã lưu trữ khóa học");
    }

    @PostMapping("/{id:\\d+}/sections")
    @PreAuthorize("hasAnyRole('INSTRUCTOR','ADMIN')")
    public ResponseEntity<ApiResponse<SectionResponse>> addSection(@PathVariable Long id,
                                                                    @Valid @RequestBody SectionRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.created(content.addSection(AuthenticatedUser.current(), id, req)));
    }
}
