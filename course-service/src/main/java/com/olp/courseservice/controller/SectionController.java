package com.olp.courseservice.controller;

import com.olp.common.web.api.ApiResponse;
import com.olp.common.web.security.AuthenticatedUser;
import com.olp.courseservice.dto.LessonRequest;
import com.olp.courseservice.dto.LessonResponse;
import com.olp.courseservice.dto.SectionRequest;
import com.olp.courseservice.dto.SectionResponse;
import com.olp.courseservice.service.ContentService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/sections")
@PreAuthorize("hasAnyRole('INSTRUCTOR','ADMIN')")
public class SectionController {

    private final ContentService content;

    public SectionController(ContentService content) {
        this.content = content;
    }

    @PutMapping("/{id:\\d+}")
    public ApiResponse<SectionResponse> update(@PathVariable Long id, @Valid @RequestBody SectionRequest req) {
        return ApiResponse.ok(content.updateSection(AuthenticatedUser.current(), id, req));
    }

    @DeleteMapping("/{id:\\d+}")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        content.deleteSection(AuthenticatedUser.current(), id);
        return ApiResponse.noData("Đã xóa chương");
    }

    @PostMapping("/{id:\\d+}/lessons")
    public ResponseEntity<ApiResponse<LessonResponse>> addLesson(@PathVariable Long id,
                                                                  @Valid @RequestBody LessonRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.created(content.addLesson(AuthenticatedUser.current(), id, req)));
    }
}
