package com.olp.progressservice.service;

import com.olp.common.web.api.ApiResponse;
import com.olp.common.web.api.PageResponse;
import com.olp.common.web.exception.AppException;
import com.olp.common.web.security.AuthenticatedUser;
import com.olp.progressservice.client.CourseClient;
import com.olp.progressservice.client.EnrollmentClient;
import com.olp.progressservice.domain.CourseProgress;
import com.olp.progressservice.domain.HistoryAction;
import com.olp.progressservice.domain.LearningHistory;
import com.olp.progressservice.domain.LessonProgress;
import com.olp.progressservice.dto.AccessResponse;
import com.olp.progressservice.dto.CourseCompletedEvent;
import com.olp.progressservice.dto.CourseInfo;
import com.olp.progressservice.dto.CourseProgressResponse;
import com.olp.progressservice.dto.HistoryResponse;
import com.olp.progressservice.dto.LessonCompletedEvent;
import com.olp.progressservice.dto.LessonRef;
import com.olp.progressservice.outbox.OutboxService;
import com.olp.progressservice.repository.CourseProgressRepository;
import com.olp.progressservice.repository.LearningHistoryRepository;
import com.olp.progressservice.repository.LessonProgressRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.List;

@Service
public class ProgressService {

    public static final String TOPIC_LESSON_COMPLETED = "progress.lesson-completed";
    public static final String TOPIC_COURSE_COMPLETED = "progress.course-completed";
    private static final int MAX_PAGE_SIZE = 50;

    private final LessonProgressRepository lessonProgress;
    private final CourseProgressRepository courseProgress;
    private final LearningHistoryRepository history;
    private final CourseClient courseClient;
    private final EnrollmentClient enrollmentClient;
    private final OutboxService outbox;
    private final Clock clock;

    public ProgressService(LessonProgressRepository lessonProgress, CourseProgressRepository courseProgress,
                           LearningHistoryRepository history, CourseClient courseClient,
                           EnrollmentClient enrollmentClient, OutboxService outbox, Clock clock) {
        this.lessonProgress = lessonProgress;
        this.courseProgress = courseProgress;
        this.history = history;
        this.courseClient = courseClient;
        this.enrollmentClient = enrollmentClient;
        this.outbox = outbox;
        this.clock = clock;
    }

    /** Ghi nhận học viên đã mở xem bài học (không đánh dấu hoàn thành). */
    @Transactional
    public CourseProgressResponse view(AuthenticatedUser user, Long lessonId) {
        LessonRef lesson = fetchLesson(lessonId);
        requireAccess(user.id(), lesson.courseId());
        Instant now = clock.instant();
        LessonProgress lp = lessonProgress.findByStudentIdAndLessonId(user.id(), lessonId)
                .orElseGet(() -> newLessonProgress(user.id(), lesson));
        if (lp.getFirstViewedAt() == null) {
            lp.setFirstViewedAt(now);
        }
        lp.setLastViewedAt(now);
        lp.setViewCount(lp.getViewCount() + 1);
        lessonProgress.save(lp);
        addHistory(user.id(), lesson.courseId(), lessonId, HistoryAction.LESSON_VIEWED, now);
        CourseProgress cp = ensureCourseProgress(user.id(), lesson.courseId(), now);
        cp.setLastActivityAt(now);
        courseProgress.save(cp);
        return response(cp);
    }

    /** Hoàn thành bài học: idempotent, làm lại không đổi kết quả và không phát sự kiện lần hai. */
    @Transactional
    public CourseProgressResponse complete(AuthenticatedUser user, Long lessonId) {
        LessonRef lesson = fetchLesson(lessonId);
        Long courseId = lesson.courseId();
        requireAccess(user.id(), courseId);
        CourseInfo course = fetchCourse(courseId);
        Instant now = clock.instant();

        CourseProgress cp = lockedCourseProgress(user.id(), courseId, now);
        LessonProgress lp = lessonProgress.findByStudentIdAndLessonId(user.id(), lessonId)
                .orElseGet(() -> newLessonProgress(user.id(), lesson));
        if (lp.isCompleted()) {
            return response(cp);
        }
        if (lp.getFirstViewedAt() == null) {
            lp.setFirstViewedAt(now);
            lp.setViewCount(lp.getViewCount() + 1);
        }
        lp.setLastViewedAt(now);
        lp.setCompletedAt(now);
        lessonProgress.saveAndFlush(lp);

        long completed = lessonProgress.countCompleted(user.id(), courseId);
        int percent = ProgressCalculator.percent(completed, course.totalLessons());
        cp.setTotalLessons((int) course.totalLessons());
        cp.setCompletedLessons((int) Math.min(completed, course.totalLessons()));
        cp.setPercentComplete(percent);
        cp.setLastActivityAt(now);
        addHistory(user.id(), courseId, lessonId, HistoryAction.LESSON_COMPLETED, now);
        outbox.enqueue(TOPIC_LESSON_COMPLETED, String.valueOf(user.id()), "LessonCompleted",
                new LessonCompletedEvent(user.id(), courseId, lessonId, percent));

        if (percent >= 100 && cp.getCompletedAt() == null) {
            cp.setCompletedAt(now);
            addHistory(user.id(), courseId, null, HistoryAction.COURSE_COMPLETED, now);
            outbox.enqueue(TOPIC_COURSE_COMPLETED, String.valueOf(user.id()), "CourseCompleted",
                    new CourseCompletedEvent(user.id(), courseId, course.title()));
        }
        courseProgress.save(cp);
        return response(cp);
    }

    @Transactional(readOnly = true)
    public CourseProgressResponse forCourse(AuthenticatedUser user, Long courseId) {
        CourseProgress cp = courseProgress.findByStudentIdAndCourseId(user.id(), courseId)
                .orElseThrow(() -> AppException.notFound("Tiến độ khóa học", courseId));
        return response(cp);
    }

    @Transactional(readOnly = true)
    public PageResponse<CourseProgressResponse> mine(AuthenticatedUser user, int page, int size) {
        return PageResponse.of(courseProgress.findByStudentId(user.id(), pageable(page, size, "lastActivityAt")),
                cp -> CourseProgressResponse.from(cp, List.of()));
    }

    @Transactional(readOnly = true)
    public PageResponse<HistoryResponse> history(AuthenticatedUser user, Long courseId, int page, int size) {
        Pageable pageable = pageable(page, size, "occurredAt");
        var result = courseId == null ? history.findByStudentId(user.id(), pageable)
                : history.findByStudentIdAndCourseId(user.id(), courseId, pageable);
        return PageResponse.of(result, HistoryResponse::from);
    }

    /** Consumer enrollment.created: tạo tiến độ 0% và ghi lịch sử. Gọi lại nhiều lần cũng an toàn. */
    @Transactional
    public void onEnrolled(Long studentId, Long courseId) {
        Instant now = clock.instant();
        if (courseProgress.findByStudentIdAndCourseId(studentId, courseId).isEmpty()) {
            ensureCourseProgress(studentId, courseId, now);
        }
        addHistory(studentId, courseId, null, HistoryAction.ENROLLED, now);
    }

    // ---------- helper ----------
    private CourseProgress lockedCourseProgress(Long studentId, Long courseId, Instant now) {
        courseProgress.insertIfAbsent(studentId, courseId, now);
        return courseProgress.findForUpdate(studentId, courseId)
                .orElseThrow(() -> AppException.unavailable("Không khởi tạo được tiến độ khóa học"));
    }

    private CourseProgress ensureCourseProgress(Long studentId, Long courseId, Instant now) {
        courseProgress.insertIfAbsent(studentId, courseId, now);
        return courseProgress.findByStudentIdAndCourseId(studentId, courseId)
                .orElseThrow(() -> AppException.unavailable("Không khởi tạo được tiến độ khóa học"));
    }

    private LessonProgress newLessonProgress(Long studentId, LessonRef lesson) {
        LessonProgress lp = new LessonProgress();
        lp.setStudentId(studentId);
        lp.setCourseId(lesson.courseId());
        lp.setLessonId(lesson.lessonId());
        return lp;
    }

    private void addHistory(Long studentId, Long courseId, Long lessonId, HistoryAction action, Instant at) {
        LearningHistory h = new LearningHistory();
        h.setStudentId(studentId);
        h.setCourseId(courseId);
        h.setLessonId(lessonId);
        h.setAction(action);
        h.setOccurredAt(at);
        history.save(h);
    }

    private CourseProgressResponse response(CourseProgress cp) {
        return CourseProgressResponse.from(cp, lessonProgress.completedLessonIds(cp.getStudentId(), cp.getCourseId()));
    }

    private void requireAccess(Long studentId, Long courseId) {
        ApiResponse<AccessResponse> r = enrollmentClient.access(studentId, courseId);
        if (r == null || r.data() == null || !r.data().allowed()) {
            throw AppException.forbidden("Bạn chưa ghi danh khóa học này");
        }
    }

    private LessonRef fetchLesson(Long lessonId) {
        ApiResponse<LessonRef> r = courseClient.lesson(lessonId);
        if (r == null || r.data() == null) {
            throw AppException.unavailable("Không lấy được thông tin bài học");
        }
        return r.data();
    }

    private CourseInfo fetchCourse(Long courseId) {
        ApiResponse<CourseInfo> r = courseClient.course(courseId);
        if (r == null || r.data() == null) {
            throw AppException.unavailable("Không lấy được thông tin khóa học");
        }
        return r.data();
    }

    private static Pageable pageable(int page, int size, String sortProperty) {
        return PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), MAX_PAGE_SIZE),
                Sort.by(Sort.Direction.DESC, sortProperty));
    }
}
