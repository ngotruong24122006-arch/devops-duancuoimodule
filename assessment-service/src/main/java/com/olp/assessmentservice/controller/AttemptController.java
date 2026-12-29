package com.olp.assessmentservice.controller;

import com.olp.assessmentservice.dto.AttemptResponse;
import com.olp.assessmentservice.dto.SubmitRequest;
import com.olp.assessmentservice.service.AttemptService;
import com.olp.common.web.api.ApiResponse;
import com.olp.common.web.api.PageResponse;
import com.olp.common.web.security.AuthenticatedUser;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
@PreAuthorize("hasRole('STUDENT')")
public class AttemptController {

    private final AttemptService attempts;

    public AttemptController(AttemptService attempts) {
        this.attempts = attempts;
    }

    @PostMapping("/assessments/{id:\\d+}/attempts")
    public ResponseEntity<ApiResponse<AttemptResponse>> start(@PathVariable Long id) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.created(attempts.start(AuthenticatedUser.current(), id)));
    }

    @PostMapping("/attempts/{id:\\d+}/submit")
    public ApiResponse<AttemptResponse> submit(@PathVariable Long id, @Valid @RequestBody SubmitRequest req) {
        return ApiResponse.ok(attempts.submit(AuthenticatedUser.current(), id, req), "Đã nộp bài");
    }

    @GetMapping("/attempts/{id:\\d+}")
    public ApiResponse<AttemptResponse> get(@PathVariable Long id) {
        return ApiResponse.ok(attempts.get(AuthenticatedUser.current(), id));
    }

    @GetMapping("/attempts/my")
    public ApiResponse<PageResponse<AttemptResponse>> mine(@RequestParam(required = false) Long assessmentId,
                                                           @RequestParam(defaultValue = "0") int page,
                                                           @RequestParam(defaultValue = "20") int size) {
        return ApiResponse.ok(attempts.mine(AuthenticatedUser.current(), assessmentId, page, size));
    }
}
