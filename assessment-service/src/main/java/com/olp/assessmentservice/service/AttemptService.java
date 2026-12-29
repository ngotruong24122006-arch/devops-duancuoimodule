package com.olp.assessmentservice.service;

import com.olp.assessmentservice.domain.Assessment;
import com.olp.assessmentservice.domain.Attempt;
import com.olp.assessmentservice.domain.AttemptAnswer;
import com.olp.assessmentservice.domain.AttemptStatus;
import com.olp.assessmentservice.domain.Question;
import com.olp.assessmentservice.domain.QuestionOption;
import com.olp.assessmentservice.dto.AssessmentGradedEvent;
import com.olp.assessmentservice.dto.AttemptResponse;
import com.olp.assessmentservice.dto.SubmitRequest;
import com.olp.assessmentservice.outbox.OutboxService;
import com.olp.assessmentservice.repository.AssessmentRepository;
import com.olp.assessmentservice.repository.AttemptAnswerRepository;
import com.olp.assessmentservice.repository.AttemptRepository;
import com.olp.assessmentservice.repository.QuestionOptionRepository;
import com.olp.assessmentservice.repository.QuestionRepository;
import com.olp.common.web.api.PageResponse;
import com.olp.common.web.exception.AppException;
import com.olp.common.web.security.AuthenticatedUser;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class AttemptService {

    public static final String TOPIC_GRADED = "assessment.graded";
    /** Cho phép trễ tối đa 30 giây (độ trễ mạng) sau hạn nộp. */
    static final Duration GRACE = Duration.ofSeconds(30);
    private static final int MAX_PAGE_SIZE = 50;

    private final AssessmentService assessmentService;
    private final AssessmentRepository assessments;
    private final QuestionRepository questions;
    private final QuestionOptionRepository options;
    private final AttemptRepository attempts;
    private final AttemptAnswerRepository answers;
    private final OutboxService outbox;
    private final Clock clock;

    public AttemptService(AssessmentService assessmentService, AssessmentRepository assessments,
                          QuestionRepository questions, QuestionOptionRepository options,
                          AttemptRepository attempts, AttemptAnswerRepository answers, OutboxService outbox,
                          Clock clock) {
        this.assessmentService = assessmentService;
        this.assessments = assessments;
        this.questions = questions;
        this.options = options;
        this.attempts = attempts;
        this.answers = answers;
        this.outbox = outbox;
        this.clock = clock;
    }

    /**
     * Bắt đầu làm bài. Đang có lượt IN_PROGRESS còn hạn thì trả lại chính lượt đó (idempotent).
     * Khóa dòng assessment để đếm số lần làm không bị vượt khi gửi đồng thời.
     */
    @Transactional
    public AttemptResponse start(AuthenticatedUser user, Long assessmentId) {
        Assessment a = assessments.findForUpdate(assessmentId)
                .orElseThrow(() -> AppException.notFound("Bài kiểm tra", assessmentId));
        if (!a.isPublished()) {
            throw AppException.notFound("Bài kiểm tra", assessmentId);
        }
        assessmentService.requireEnrolled(user, a.getCourseId());
        Instant now = clock.instant();

        Attempt open = attempts.findFirstByAssessmentIdAndStudentIdAndStatus(assessmentId, user.id(),
                AttemptStatus.IN_PROGRESS).orElse(null);
        if (open != null) {
            if (now.isBefore(open.getDeadlineAt().plus(GRACE))) {
                return AttemptResponse.from(open, assessmentService.questionViews(assessmentId, false), null);
            }
            expire(open, a, now);
        }
        long used = attempts.countByAssessmentIdAndStudentId(assessmentId, user.id());
        if (used >= a.getMaxAttempts()) {
            throw AppException.conflict("Bạn đã dùng hết " + a.getMaxAttempts() + " lượt làm bài");
        }
        Attempt attempt = new Attempt();
        attempt.setAssessmentId(assessmentId);
        attempt.setStudentId(user.id());
        attempt.setAttemptNo(attempts.maxAttemptNo(assessmentId, user.id()) + 1);
        attempt.setStatus(AttemptStatus.IN_PROGRESS);
        attempt.setStartedAt(now);
        attempt.setDeadlineAt(now.plus(Duration.ofMinutes(a.getDurationMinutes())));
        Attempt saved = attempts.save(attempt);
        return AttemptResponse.from(saved, assessmentService.questionViews(assessmentId, false), null);
    }

    /**
     * Nộp bài: idempotent (nộp lại trả kết quả cũ). Quá hạn + 30 giây thì lượt làm bị EXPIRED, 0 điểm.
     */
    @Transactional
    public AttemptResponse submit(AuthenticatedUser user, Long attemptId, SubmitRequest req) {
        Attempt attempt = ownAttempt(user, attemptId);
        Assessment a = assessments.findById(attempt.getAssessmentId())
                .orElseThrow(() -> AppException.notFound("Bài kiểm tra", attempt.getAssessmentId()));
        if (attempt.getStatus() != AttemptStatus.IN_PROGRESS) {
            return result(attempt);
        }
        Instant now = clock.instant();
        if (now.isAfter(attempt.getDeadlineAt().plus(GRACE))) {
            expire(attempt, a, now);
            return result(attempt);
        }
        Map<Long, Set<Long>> given = new HashMap<>();
        for (SubmitRequest.AnswerRequest ans : req.answers()) {
            given.merge(ans.questionId(), new HashSet<>(ans.optionIds()), (x, y) -> {
                x.addAll(y);
                return x;
            });
        }
        grade(attempt, a, given, now, AttemptStatus.SUBMITTED);
        return result(attempt);
    }

    @Transactional(readOnly = true)
    public AttemptResponse get(AuthenticatedUser user, Long attemptId) {
        return result(ownAttempt(user, attemptId));
    }

    @Transactional(readOnly = true)
    public PageResponse<AttemptResponse> mine(AuthenticatedUser user, Long assessmentId, int page, int size) {
        Pageable pageable = pageable(page, size);
        var result = assessmentId == null ? attempts.findByStudentId(user.id(), pageable)
                : attempts.findByStudentIdAndAssessmentId(user.id(), assessmentId, pageable);
        return PageResponse.of(result, at -> AttemptResponse.from(at, null, null));
    }

    /** Giảng viên xem kết quả mọi học viên của bài kiểm tra thuộc khóa học của mình. */
    @Transactional(readOnly = true)
    public PageResponse<AttemptResponse> results(AuthenticatedUser user, Long assessmentId, int page, int size) {
        Assessment a = assessmentService.find(assessmentId);
        assessmentService.requireOwnership(user, a.getCourseId());
        return PageResponse.of(attempts.findByAssessmentId(assessmentId, pageable(page, size)),
                at -> AttemptResponse.from(at, null, null));
    }

    // ---------- helper ----------
    private void expire(Attempt attempt, Assessment a, Instant now) {
        grade(attempt, a, Map.of(), now, AttemptStatus.EXPIRED);
    }

    private void grade(Attempt attempt, Assessment a, Map<Long, Set<Long>> given, Instant now,
                       AttemptStatus finalStatus) {
        List<Question> qs = questions.findByAssessmentIdOrderByPositionAscIdAsc(a.getId());
        Map<Long, List<QuestionOption>> opts = options
                .findByQuestionIdInOrderByIdAsc(qs.stream().map(Question::getId).toList()).stream()
                .collect(Collectors.groupingBy(QuestionOption::getQuestionId));
        List<Grader.QuestionKey> keys = qs.stream().map(q -> {
            List<QuestionOption> list = opts.getOrDefault(q.getId(), List.of());
            return new Grader.QuestionKey(q.getId(), q.getPoints(),
                    list.stream().map(QuestionOption::getId).collect(Collectors.toSet()),
                    list.stream().filter(QuestionOption::isCorrect).map(QuestionOption::getId)
                            .collect(Collectors.toSet()));
        }).toList();
        Grader.Result graded = Grader.grade(keys, given, a.getPassingPercent());

        for (Grader.QuestionResult r : graded.questions()) {
            AttemptAnswer row = new AttemptAnswer();
            row.setAttemptId(attempt.getId());
            row.setQuestionId(r.questionId());
            row.setSelectedOptionIds(r.selected().stream().sorted().map(String::valueOf)
                    .collect(Collectors.joining(",")));
            row.setCorrect(r.correct());
            row.setPointsAwarded(r.pointsAwarded());
            answers.save(row);
        }
        attempt.setStatus(finalStatus);
        attempt.setSubmittedAt(now);
        attempt.setScore(graded.score());
        attempt.setMaxScore(graded.maxScore());
        attempt.setPercent(graded.percent());
        attempt.setPassed(graded.passed());
        // flush ngay: lượt cũ phải rời IN_PROGRESS trước khi INSERT lượt mới (unique index một lượt đang mở)
        attempts.saveAndFlush(attempt);
        outbox.enqueue(TOPIC_GRADED, String.valueOf(attempt.getStudentId()), "AssessmentGraded",
                new AssessmentGradedEvent(attempt.getId(), a.getId(), a.getTitle(), a.getCourseId(),
                        attempt.getStudentId(), graded.score(), graded.maxScore(), graded.percent(),
                        graded.passed()));
    }

    private AttemptResponse result(Attempt attempt) {
        List<AttemptResponse.AnswerResult> results = answers.findByAttemptId(attempt.getId()).stream()
                .map(r -> new AttemptResponse.AnswerResult(r.getQuestionId(), r.isCorrect(), r.getPointsAwarded()))
                .toList();
        return AttemptResponse.from(attempt, null, results);
    }

    private Attempt ownAttempt(AuthenticatedUser user, Long attemptId) {
        return attempts.findById(attemptId).filter(a -> a.getStudentId().equals(user.id()))
                .orElseThrow(() -> AppException.notFound("Lượt làm bài", attemptId));
    }

    private static Pageable pageable(int page, int size) {
        return PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), MAX_PAGE_SIZE),
                Sort.by(Sort.Direction.DESC, "id"));
    }
}
