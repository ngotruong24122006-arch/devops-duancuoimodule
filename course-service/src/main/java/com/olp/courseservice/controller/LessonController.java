package com.olp.courseservice.controller;

import com.olp.common.web.api.ApiResponse;
import com.olp.common.web.security.AuthenticatedUser;
import com.olp.courseservice.dto.LessonRequest;
import com.olp.courseservice.dto.LessonResponse;
import com.olp.courseservice.dto.MaterialRequest;
import com.olp.courseservice.dto.MaterialResponse;
import com.olp.courseservice.service.ContentService;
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
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api")
public class LessonController {

    private final ContentService content;

    public LessonController(ContentService content) {
        this.content = content;
    }

    @GetMapping("/lessons/{id:\\d+}")
    public ApiResponse<LessonResponse> get(@PathVariable Long id) {
        return ApiResponse.ok(content.getLesson(AuthenticatedUser.current(), id));
    }

    @PutMapping("/lessons/{id:\\d+}")
    @PreAuthorize("hasAnyRole('INSTRUCTOR','ADMIN')")
    public ApiResponse<LessonResponse> update(@PathVariable Long id, @Valid @RequestBody LessonRequest req) {
        return ApiResponse.ok(content.updateLesson(AuthenticatedUser.current(), id, req));
    }

    @DeleteMapping("/lessons/{id:\\d+}")
    @PreAuthorize("hasAnyRole('INSTRUCTOR','ADMIN')")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        content.deleteLesson(AuthenticatedUser.current(), id);
        return ApiResponse.noData("Đã xóa bài học");
    }

    @GetMapping("/lessons/{id:\\d+}/materials")
    public ApiResponse<List<MaterialResponse>> materials(@PathVariable Long id) {
        return ApiResponse.ok(content.listMaterials(AuthenticatedUser.current(), id));
    }

    @PostMapping("/lessons/{id:\\d+}/materials")
    @PreAuthorize("hasAnyRole('INSTRUCTOR','ADMIN')")
    public ResponseEntity<ApiResponse<MaterialResponse>> addMaterial(@PathVariable Long id,
                                                                      @Valid @RequestBody MaterialRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.created(content.addMaterial(AuthenticatedUser.current(), id, req)));
    }

    @DeleteMapping("/materials/{id:\\d+}")
    @PreAuthorize("hasAnyRole('INSTRUCTOR','ADMIN')")
    public ApiResponse<Void> deleteMaterial(@PathVariable Long id) {
        content.deleteMaterial(AuthenticatedUser.current(), id);
        return ApiResponse.noData("Đã xóa tài liệu");
    }
}
