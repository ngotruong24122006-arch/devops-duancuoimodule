package com.olp.enrollmentservice.service;

import com.olp.common.web.api.ApiResponse;
import com.olp.common.web.api.PageResponse;
import com.olp.common.web.exception.AppException;
import com.olp.common.web.security.AuthenticatedUser;
import com.olp.enrollmentservice.client.CourseClient;
import com.olp.enrollmentservice.domain.Enrollment;
import com.olp.enrollmentservice.domain.EnrollmentStatus;
import com.olp.enrollmentservice.dto.AccessResponse;
import com.olp.enrollmentservice.dto.CourseInfo;
import com.olp.enrollmentservice.dto.EnrollmentCheckResponse;
import com.olp.enrollmentservice.dto.EnrollmentEvent;
import com.olp.enrollmentservice.dto.EnrollmentResponse;
import com.olp.enrollmentservice.outbox.OutboxService;
import com.olp.enrollmentservice.repository.EnrollmentRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.EnumSet;

@Service
public class EnrollmentService {

    public static final String TOPIC_CREATED = "enrollment.created";
    public static final String TOPIC_CANCELLED = "enrollment.cancelled";
    private static final int MAX_PAGE_SIZE = 50;

    private final EnrollmentRepository enrollments;
    private final CourseClient courseClient;
    private final OutboxService outbox;
    private final Clock clock;

    public EnrollmentService(EnrollmentRepository enrollments, CourseClient courseClient, OutboxService outbox,
                             Clock clock) {
        this.enrollments = enrollments;
        this.courseClient = courseClient;
        this.outbox = outbox;
        this.clock = clock;
    }

    /**
     * Ghi danh: khóa học phải PUBLISHED; đã ACTIVE/COMPLETED thì 409; từng CANCELLED thì kích hoạt lại.
     * Ràng buộc UNIQUE (student_id, course_id) là chốt chặn cuối khi hai request đến cùng lúc.
     */
    @Transactional
    public EnrollmentResponse enroll(AuthenticatedUser user, Long courseId) {
        CourseInfo course = fetchCourse(courseId);
        if (!"PUBLISHED".equals(course.status())) {
            throw AppException.badRequest("Khóa học chưa được xuất bản");
        }
        Instant now = clock.instant();
        Enrollment enrollment = enrollments.findByStudentIdAndCourseId(user.id(), courseId).orElse(null);
        if (enrollment != null && enrollment.grantsAccess()) {
            throw AppException.conflict("Bạn đã ghi danh khóa học này");
        }
        if (enrollment == null) {
            enrollment = new Enrollment();
            enrollment.setStudentId(user.id());
            enrollment.setCourseId(courseId);
        }
        enrollment.setCourseTitle(course.title());
        enrollment.setStatus(EnrollmentStatus.ACTIVE);
        enrollment.setEnrolledAt(now);
        enrollment.setCancelledAt(null);
        enrollment.setCompletedAt(null);
        enrollment.setUpdatedAt(now);
        Enrollment saved = enrollments.saveAndFlush(enrollment);
        outbox.enqueue(TOPIC_CREATED, String.valueOf(saved.getStudentId()), "EnrollmentCreated",
                new EnrollmentEvent(saved.getId(), saved.getStudentId(), courseId, course.title(),
                        course.instructorId()));
        return EnrollmentResponse.from(saved);
    }

    @Transactional
    public EnrollmentResponse cancel(AuthenticatedUser user, Long enrollmentId) {
        Enrollment enrollment = enrollments.findById(enrollmentId)
                .filter(e -> e.getStudentId().equals(user.id()))
                .orElseThrow(() -> AppException.notFound("Ghi danh", enrollmentId));
        if (enrollment.getStatus() == EnrollmentStatus.CANCELLED) {
            return EnrollmentResponse.from(enrollment);
        }
        if (enrollment.getStatus() == EnrollmentStatus.COMPLETED) {
            throw AppException.conflict("Không thể hủy khóa học đã hoàn thành");
        }
        Instant now = clock.instant();
        enrollment.setStatus(EnrollmentStatus.CANCELLED);
        enrollment.setCancelledAt(now);
        enrollment.setUpdatedAt(now);
        enrollments.save(enrollment);
        outbox.enqueue(TOPIC_CANCELLED, String.valueOf(enrollment.getStudentId()), "EnrollmentCancelled",
                new EnrollmentEvent(enrollment.getId(), enrollment.getStudentId(), enrollment.getCourseId(),
                        enrollment.getCourseTitle(), null));
        return EnrollmentResponse.from(enrollment);
    }

    @Transactional(readOnly = true)
    public PageResponse<EnrollmentResponse> mine(AuthenticatedUser user, EnrollmentStatus status, int page,
                                                 int size) {
        Pageable pageable = pageable(page, size, "enrolledAt");
        var result = status == null ? enrollments.findByStudentId(user.id(), pageable)
                : enrollments.findByStudentIdAndStatus(user.id(), status, pageable);
        return PageResponse.of(result, EnrollmentResponse::from);
    }

    @Transactional(readOnly = true)
    public EnrollmentCheckResponse check(AuthenticatedUser user, Long courseId) {
        return new EnrollmentCheckResponse(courseId, hasAccess(user.id(), courseId));
    }

    /** Giảng viên chỉ xem được danh sách học viên của khóa học do mình sở hữu (ADMIN xem tất cả). */
    @Transactional(readOnly = true)
    public PageResponse<EnrollmentResponse> forCourse(AuthenticatedUser user, Long courseId, int page, int size) {
        CourseInfo course = fetchCourse(courseId);
        if (!user.isAdmin() && !course.instructorId().equals(user.id())) {
            throw AppException.forbidden("Bạn không phải chủ sở hữu khóa học này");
        }
        return PageResponse.of(enrollments.findByCourseId(courseId, pageable(page, size, "enrolledAt")),
                EnrollmentResponse::from);
    }

    @Transactional(readOnly = true)
    public AccessResponse access(Long studentId, Long courseId) {
        return new AccessResponse(hasAccess(studentId, courseId));
    }

    /** Gọi từ consumer khi tiến độ báo đã hoàn thành khóa học. */
    @Transactional
    public void markCompleted(Long studentId, Long courseId) {
        enrollments.findByStudentIdAndCourseId(studentId, courseId)
                .filter(e -> e.getStatus() == EnrollmentStatus.ACTIVE)
                .ifPresent(e -> {
                    Instant now = clock.instant();
                    e.setStatus(EnrollmentStatus.COMPLETED);
                    e.setCompletedAt(now);
                    e.setUpdatedAt(now);
                    enrollments.save(e);
                });
    }

    private boolean hasAccess(Long studentId, Long courseId) {
        return enrollments.existsByStudentIdAndCourseIdAndStatusIn(studentId, courseId,
                EnumSet.of(EnrollmentStatus.ACTIVE, EnrollmentStatus.COMPLETED));
    }

    private CourseInfo fetchCourse(Long courseId) {
        ApiResponse<CourseInfo> response = courseClient.course(courseId);
        if (response == null || response.data() == null) {
            throw AppException.unavailable("Không lấy được thông tin khóa học");
        }
        return response.data();
    }

    private static Pageable pageable(int page, int size, String sortProperty) {
        return PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), MAX_PAGE_SIZE),
                Sort.by(Sort.Direction.DESC, sortProperty));
    }
}
