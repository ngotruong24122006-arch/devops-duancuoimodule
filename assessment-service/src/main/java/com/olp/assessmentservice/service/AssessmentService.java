package com.olp.assessmentservice.service;

import com.olp.assessmentservice.client.CourseClient;
import com.olp.assessmentservice.client.EnrollmentClient;
import com.olp.assessmentservice.domain.Assessment;
import com.olp.assessmentservice.domain.Question;
import com.olp.assessmentservice.domain.QuestionOption;
import com.olp.assessmentservice.domain.QuestionType;
import com.olp.assessmentservice.dto.AccessResponse;
import com.olp.assessmentservice.dto.AssessmentDetailResponse;
import com.olp.assessmentservice.dto.AssessmentRequest;
import com.olp.assessmentservice.dto.AssessmentResponse;
import com.olp.assessmentservice.dto.CourseInfo;
import com.olp.assessmentservice.dto.QuestionRequest;
import com.olp.assessmentservice.dto.QuestionResponse;
import com.olp.assessmentservice.repository.AssessmentRepository;
import com.olp.assessmentservice.repository.AttemptRepository;
import com.olp.assessmentservice.repository.QuestionOptionRepository;
import com.olp.assessmentservice.repository.QuestionRepository;
import com.olp.common.web.api.ApiResponse;
import com.olp.common.web.exception.AppException;
import com.olp.common.web.security.AuthenticatedUser;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Quản lý bài kiểm tra + câu hỏi (giảng viên) và xem đề (học viên, không lộ đáp án). */
@Service
public class AssessmentService {

    private final AssessmentRepository assessments;
    private final QuestionRepository questions;
    private final QuestionOptionRepository options;
    private final AttemptRepository attempts;
    private final CourseClient courseClient;
    private final EnrollmentClient enrollmentClient;
    private final Clock clock;

    public AssessmentService(AssessmentRepository assessments, QuestionRepository questions,
                             QuestionOptionRepository options, AttemptRepository attempts,
                             CourseClient courseClient, EnrollmentClient enrollmentClient, Clock clock) {
        this.assessments = assessments;
        this.questions = questions;
        this.options = options;
        this.attempts = attempts;
        this.courseClient = courseClient;
        this.enrollmentClient = enrollmentClient;
        this.clock = clock;
    }

    @Transactional
    public AssessmentResponse create(AuthenticatedUser user, AssessmentRequest req) {
        requireOwnership(user, req.courseId());
        Assessment a = new Assessment();
        a.setCourseId(req.courseId());
        a.setCreatedBy(user.id());
        a.setPublished(false);
        a.setCreatedAt(clock.instant());
        apply(a, req);
        return AssessmentResponse.from(assessments.save(a), 0);
    }

    @Transactional
    public AssessmentResponse update(AuthenticatedUser user, Long id, AssessmentRequest req) {
        Assessment a = find(id);
        requireOwnership(user, a.getCourseId());
        if (!a.getCourseId().equals(req.courseId())) {
            throw AppException.badRequest("Không thể chuyển bài kiểm tra sang khóa học khác");
        }
        if (attempts.existsByAssessmentId(id)) {
            throw AppException.conflict("Bài kiểm tra đã có lượt làm bài, không thể sửa cấu hình");
        }
        apply(a, req);
        return AssessmentResponse.from(assessments.save(a), questions.countByAssessmentId(id));
    }

    @Transactional
    public void delete(AuthenticatedUser user, Long id) {
        Assessment a = find(id);
        requireOwnership(user, a.getCourseId());
        if (attempts.existsByAssessmentId(id)) {
            throw AppException.conflict("Bài kiểm tra đã có lượt làm bài, không thể xóa");
        }
        for (Question q : questions.findByAssessmentIdOrderByPositionAscIdAsc(id)) {
            options.deleteByQuestionId(q.getId());
            questions.delete(q);
        }
        assessments.delete(a);
    }

    @Transactional
    public AssessmentResponse publish(AuthenticatedUser user, Long id) {
        Assessment a = find(id);
        requireOwnership(user, a.getCourseId());
        long count = questions.countByAssessmentId(id);
        if (count == 0) {
            throw AppException.badRequest("Cần ít nhất một câu hỏi trước khi xuất bản");
        }
        a.setPublished(true);
        a.setUpdatedAt(clock.instant());
        return AssessmentResponse.from(assessments.save(a), count);
    }

    @Transactional
    public AssessmentResponse unpublish(AuthenticatedUser user, Long id) {
        Assessment a = find(id);
        requireOwnership(user, a.getCourseId());
        a.setPublished(false);
        a.setUpdatedAt(clock.instant());
        return AssessmentResponse.from(assessments.save(a), questions.countByAssessmentId(id));
    }

    // ---------- câu hỏi ----------
    @Transactional
    public QuestionResponse addQuestion(AuthenticatedUser user, Long assessmentId, QuestionRequest req) {
        Assessment a = find(assessmentId);
        requireOwnership(user, a.getCourseId());
        requireNoAttempts(assessmentId);
        validateOptions(req);
        Question q = new Question();
        q.setAssessmentId(assessmentId);
        q.setPosition(req.position() != null ? req.position() : questions.maxPosition(assessmentId) + 1);
        applyQuestion(q, req);
        return saveQuestion(q, req, true);
    }

    @Transactional
    public QuestionResponse updateQuestion(AuthenticatedUser user, Long questionId, QuestionRequest req) {
        Question q = findQuestion(questionId);
        Assessment a = find(q.getAssessmentId());
        requireOwnership(user, a.getCourseId());
        requireNoAttempts(a.getId());
        validateOptions(req);
        if (req.position() != null) {
            q.setPosition(req.position());
        }
        applyQuestion(q, req);
        options.deleteByQuestionId(questionId);
        return saveQuestion(q, req, true);
    }

    @Transactional
    public void deleteQuestion(AuthenticatedUser user, Long questionId) {
        Question q = findQuestion(questionId);
        Assessment a = find(q.getAssessmentId());
        requireOwnership(user, a.getCourseId());
        requireNoAttempts(a.getId());
        options.deleteByQuestionId(questionId);
        questions.delete(q);
        if (a.isPublished() && questions.countByAssessmentId(a.getId()) == 0) {
            a.setPublished(false);
            assessments.save(a);
        }
    }

    // ---------- đọc ----------
    @Transactional(readOnly = true)
    public AssessmentDetailResponse get(AuthenticatedUser user, Long id) {
        Assessment a = find(id);
        boolean owner = canManage(user, a.getCourseId());
        if (!owner) {
            if (!a.isPublished()) {
                throw AppException.notFound("Bài kiểm tra", id);
            }
            requireEnrolled(user, a.getCourseId());
        }
        return new AssessmentDetailResponse(
                AssessmentResponse.from(a, questions.countByAssessmentId(id)), owner ? questionViews(id, true) : List.of());
    }

    @Transactional(readOnly = true)
    public List<AssessmentResponse> forCourse(AuthenticatedUser user, Long courseId) {
        boolean owner = canManage(user, courseId);
        if (!owner) {
            requireEnrolled(user, courseId);
        }
        List<Assessment> list = owner ? assessments.findByCourseIdOrderByIdAsc(courseId)
                : assessments.findByCourseIdAndPublishedTrueOrderByIdAsc(courseId);
        return list.stream().map(a -> AssessmentResponse.from(a, questions.countByAssessmentId(a.getId()))).toList();
    }

    // ---------- dùng chung với AttemptService ----------
    Assessment find(Long id) {
        return assessments.findById(id).orElseThrow(() -> AppException.notFound("Bài kiểm tra", id));
    }

    List<QuestionResponse> questionViews(Long assessmentId, boolean revealAnswers) {
        List<Question> qs = questions.findByAssessmentIdOrderByPositionAscIdAsc(assessmentId);
        if (qs.isEmpty()) {
            return List.of();
        }
        Map<Long, List<QuestionOption>> byQuestion = new HashMap<>();
        for (QuestionOption o : options.findByQuestionIdInOrderByIdAsc(qs.stream().map(Question::getId).toList())) {
            byQuestion.computeIfAbsent(o.getQuestionId(), k -> new ArrayList<>()).add(o);
        }
        return qs.stream().map(q -> new QuestionResponse(q.getId(), q.getText(), q.getType(), q.getPoints(),
                q.getPosition(), byQuestion.getOrDefault(q.getId(), List.of()).stream()
                .map(o -> new QuestionResponse.OptionResponse(o.getId(), o.getText(),
                        revealAnswers ? o.isCorrect() : null)).toList())).toList();
    }

    void requireEnrolled(AuthenticatedUser user, Long courseId) {
        ApiResponse<AccessResponse> r = enrollmentClient.access(user.id(), courseId);
        if (r == null || r.data() == null || !r.data().allowed()) {
            throw AppException.forbidden("Bạn cần ghi danh khóa học để làm bài kiểm tra");
        }
    }

    boolean canManage(AuthenticatedUser user, Long courseId) {
        if (user.isAdmin()) {
            return true;
        }
        return user.hasRole("INSTRUCTOR") && fetchCourse(courseId).instructorId().equals(user.id());
    }

    void requireOwnership(AuthenticatedUser user, Long courseId) {
        if (!canManage(user, courseId)) {
            throw AppException.forbidden("Bạn không phải chủ sở hữu khóa học này");
        }
    }

    // ---------- helper ----------
    private CourseInfo fetchCourse(Long courseId) {
        ApiResponse<CourseInfo> r = courseClient.course(courseId);
        if (r == null || r.data() == null) {
            throw AppException.unavailable("Không lấy được thông tin khóa học");
        }
        return r.data();
    }

    private void apply(Assessment a, AssessmentRequest req) {
        a.setTitle(req.title().trim());
        a.setDescription(req.description());
        a.setDurationMinutes(req.durationMinutes());
        a.setMaxAttempts(req.maxAttempts());
        a.setPassingPercent(req.passingPercent());
        a.setUpdatedAt(clock.instant());
    }

    private void applyQuestion(Question q, QuestionRequest req) {
        q.setText(req.text().trim());
        q.setType(req.type());
        q.setPoints(req.points());
    }

    private QuestionResponse saveQuestion(Question q, QuestionRequest req, boolean reveal) {
        Question saved = questions.save(q);
        for (QuestionRequest.OptionRequest o : req.options()) {
            QuestionOption option = new QuestionOption();
            option.setQuestionId(saved.getId());
            option.setText(o.text().trim());
            option.setCorrect(o.correct());
            options.save(option);
        }
        return new QuestionResponse(saved.getId(), saved.getText(), saved.getType(), saved.getPoints(),
                saved.getPosition(), options.findByQuestionIdOrderByIdAsc(saved.getId()).stream()
                .map(o -> new QuestionResponse.OptionResponse(o.getId(), o.getText(), reveal ? o.isCorrect() : null))
                .toList());
    }

    /** Một đáp án đúng cho SINGLE_CHOICE, ít nhất một cho MULTIPLE_CHOICE. */
    static void validateOptions(QuestionRequest req) {
        long correct = req.options().stream().filter(QuestionRequest.OptionRequest::correct).count();
        if (req.type() == QuestionType.SINGLE_CHOICE && correct != 1) {
            throw AppException.badRequest("Câu hỏi một đáp án phải có đúng 1 lựa chọn đúng");
        }
        if (req.type() == QuestionType.MULTIPLE_CHOICE && correct < 1) {
            throw AppException.badRequest("Câu hỏi nhiều đáp án phải có ít nhất 1 lựa chọn đúng");
        }
    }

    private void requireNoAttempts(Long assessmentId) {
        if (attempts.existsByAssessmentId(assessmentId)) {
            throw AppException.conflict("Bài kiểm tra đã có lượt làm bài, không thể sửa câu hỏi");
        }
    }

    private Question findQuestion(Long id) {
        return questions.findById(id).orElseThrow(() -> AppException.notFound("Câu hỏi", id));
    }
}
