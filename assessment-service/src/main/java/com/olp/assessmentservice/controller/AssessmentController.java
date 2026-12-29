package com.olp.assessmentservice.controller;

import com.olp.assessmentservice.dto.AssessmentDetailResponse;
import com.olp.assessmentservice.dto.AssessmentRequest;
import com.olp.assessmentservice.dto.AssessmentResponse;
import com.olp.assessmentservice.dto.AttemptResponse;
import com.olp.assessmentservice.dto.QuestionRequest;
import com.olp.assessmentservice.dto.QuestionResponse;
import com.olp.assessmentservice.service.AssessmentService;
import com.olp.assessmentservice.service.AttemptService;
import com.olp.common.web.api.ApiResponse;
import com.olp.common.web.api.PageResponse;
import com.olp.common.web.security.AuthenticatedUser;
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

import java.util.List;

@RestController
@RequestMapping("/api")
public class AssessmentController {

    private final AssessmentService assessments;
    private final AttemptService attempts;

    public AssessmentController(AssessmentService assessments, AttemptService attempts) {
        this.assessments = assessments;
        this.attempts = attempts;
    }

    @PostMapping("/assessments")
    @PreAuthorize("hasAnyRole('INSTRUCTOR','ADMIN')")
    public ResponseEntity<ApiResponse<AssessmentResponse>> create(@Valid @RequestBody AssessmentRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.created(assessments.create(AuthenticatedUser.current(), req)));
    }

    @GetMapping("/assessments/course/{courseId:\\d+}")
    public ApiResponse<List<AssessmentResponse>> forCourse(@PathVariable Long courseId) {
        return ApiResponse.ok(assessments.forCourse(AuthenticatedUser.current(), courseId));
    }

    @GetMapping("/assessments/{id:\\d+}")
    public ApiResponse<AssessmentDetailResponse> get(@PathVariable Long id) {
        return ApiResponse.ok(assessments.get(AuthenticatedUser.current(), id));
    }

    @PutMapping("/assessments/{id:\\d+}")
    @PreAuthorize("hasAnyRole('INSTRUCTOR','ADMIN')")
    public ApiResponse<AssessmentResponse> update(@PathVariable Long id, @Valid @RequestBody AssessmentRequest req) {
        return ApiResponse.ok(assessments.update(AuthenticatedUser.current(), id, req));
    }

    @DeleteMapping("/assessments/{id:\\d+}")
    @PreAuthorize("hasAnyRole('INSTRUCTOR','ADMIN')")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        assessments.delete(AuthenticatedUser.current(), id);
        return ApiResponse.noData("Đã xóa bài kiểm tra");
    }

    @PostMapping("/assessments/{id:\\d+}/publish")
    @PreAuthorize("hasAnyRole('INSTRUCTOR','ADMIN')")
    public ApiResponse<AssessmentResponse> publish(@PathVariable Long id) {
        return ApiResponse.ok(assessments.publish(AuthenticatedUser.current(), id), "Đã xuất bản bài kiểm tra");
    }

    @PostMapping("/assessments/{id:\\d+}/unpublish")
    @PreAuthorize("hasAnyRole('INSTRUCTOR','ADMIN')")
    public ApiResponse<AssessmentResponse> unpublish(@PathVariable Long id) {
        return ApiResponse.ok(assessments.unpublish(AuthenticatedUser.current(), id));
    }

    @PostMapping("/assessments/{id:\\d+}/questions")
    @PreAuthorize("hasAnyRole('INSTRUCTOR','ADMIN')")
    public ResponseEntity<ApiResponse<QuestionResponse>> addQuestion(@PathVariable Long id,
                                                                      @Valid @RequestBody QuestionRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.created(assessments.addQuestion(AuthenticatedUser.current(), id, req)));
    }

    @PutMapping("/questions/{id:\\d+}")
    @PreAuthorize("hasAnyRole('INSTRUCTOR','ADMIN')")
    public ApiResponse<QuestionResponse> updateQuestion(@PathVariable Long id,
                                                        @Valid @RequestBody QuestionRequest req) {
        return ApiResponse.ok(assessments.updateQuestion(AuthenticatedUser.current(), id, req));
    }

    @DeleteMapping("/questions/{id:\\d+}")
    @PreAuthorize("hasAnyRole('INSTRUCTOR','ADMIN')")
    public ApiResponse<Void> deleteQuestion(@PathVariable Long id) {
        assessments.deleteQuestion(AuthenticatedUser.current(), id);
        return ApiResponse.noData("Đã xóa câu hỏi");
    }

    @GetMapping("/assessments/{id:\\d+}/results")
    @PreAuthorize("hasAnyRole('INSTRUCTOR','ADMIN')")
    public ApiResponse<PageResponse<AttemptResponse>> results(@PathVariable Long id,
                                                              @RequestParam(defaultValue = "0") int page,
                                                              @RequestParam(defaultValue = "20") int size) {
        return ApiResponse.ok(attempts.results(AuthenticatedUser.current(), id, page, size));
    }
}
