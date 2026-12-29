package com.olp.courseservice.service;

import com.olp.common.web.api.PageResponse;
import com.olp.common.web.exception.AppException;
import com.olp.common.web.security.AuthenticatedUser;
import com.olp.courseservice.cache.CourseCache;
import com.olp.courseservice.domain.Category;
import com.olp.courseservice.domain.Course;
import com.olp.courseservice.domain.CourseStatus;
import com.olp.courseservice.domain.Lesson;
import com.olp.courseservice.domain.Section;
import com.olp.courseservice.dto.CoursePublishedEvent;
import com.olp.courseservice.dto.CourseInternalResponse;
import com.olp.courseservice.dto.CourseRequest;
import com.olp.courseservice.dto.CourseResponse;
import com.olp.courseservice.dto.CurriculumResponse;
import com.olp.courseservice.dto.LessonRefResponse;
import com.olp.courseservice.outbox.OutboxService;
import com.olp.courseservice.repository.CategoryRepository;
import com.olp.courseservice.repository.CourseRepository;
import com.olp.courseservice.repository.LessonRepository;
import com.olp.courseservice.repository.SectionRepository;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.Clock;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class CourseService {

    public static final String TOPIC_PUBLISHED = "course.published";
    private static final int MAX_PAGE_SIZE = 50;

    private final CourseRepository courses;
    private final CategoryRepository categories;
    private final SectionRepository sections;
    private final LessonRepository lessons;
    private final CourseCache cache;
    private final OutboxService outbox;
    private final Clock clock;

    public CourseService(CourseRepository courses, CategoryRepository categories, SectionRepository sections,
                         LessonRepository lessons, CourseCache cache, OutboxService outbox, Clock clock) {
        this.courses = courses;
        this.categories = categories;
        this.sections = sections;
        this.lessons = lessons;
        this.cache = cache;
        this.outbox = outbox;
        this.clock = clock;
    }

    @Transactional
    public CourseResponse create(AuthenticatedUser user, CourseRequest req) {
        requireCategory(req.categoryId());
        Course course = new Course();
        course.setTitle(req.title().trim());
        course.setDescription(req.description());
        course.setCategoryId(req.categoryId());
        course.setThumbnailUrl(req.thumbnailUrl());
        course.setInstructorId(user.id());
        course.setStatus(CourseStatus.DRAFT);
        course.setCreatedAt(clock.instant());
        course.setUpdatedAt(clock.instant());
        return toResponse(courses.save(course));
    }

    @Transactional
    public CourseResponse update(AuthenticatedUser user, Long id, CourseRequest req) {
        Course course = find(id);
        CoursePolicy.assertCanManage(user, course);
        requireCategory(req.categoryId());
        course.setTitle(req.title().trim());
        course.setDescription(req.description());
        course.setCategoryId(req.categoryId());
        course.setThumbnailUrl(req.thumbnailUrl());
        course.setUpdatedAt(clock.instant());
        CourseResponse response = toResponse(courses.save(course));
        evictAfterCommit(id);
        return response;
    }

    /** Khóa PUBLISHED ai cũng xem được; khóa DRAFT/ARCHIVED chỉ chủ sở hữu và admin (người khác nhận 404). */
    @Transactional(readOnly = true)
    public CourseResponse get(Long id, AuthenticatedUser user) {
        CourseResponse cached = cache.getCourse(id).orElse(null);
        if (cached != null) {
            return cached;
        }
        Course course = find(id);
        if (course.getStatus() == CourseStatus.PUBLISHED) {
            CourseResponse response = toResponse(course);
            cache.putCourse(response);
            return response;
        }
        if (!CoursePolicy.canManage(user, course)) {
            throw AppException.notFound("Khóa học", id);
        }
        return toResponse(course);
    }

    @Transactional(readOnly = true)
    public PageResponse<CourseResponse> search(String q, Long categoryId, int page, int size) {
        String pattern = q == null || q.isBlank() ? null : "%" + q.trim().toLowerCase(Locale.ROOT) + "%";
        Specification<Course> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.equal(root.get("status"), CourseStatus.PUBLISHED));
            if (pattern != null) {
                predicates.add(cb.like(cb.lower(root.get("title")), pattern));
            }
            if (categoryId != null) {
                predicates.add(cb.equal(root.get("categoryId"), categoryId));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
        Pageable pageable = pageable(page, size, Sort.by(Sort.Direction.DESC, "publishedAt", "id"));
        return toPage(courses.findAll(spec, pageable));
    }

    @Transactional(readOnly = true)
    public PageResponse<CourseResponse> mine(AuthenticatedUser user, int page, int size) {
        Pageable pageable = pageable(page, size, Sort.by(Sort.Direction.DESC, "id"));
        return toPage(courses.findByInstructorId(user.id(), pageable));
    }

    @Transactional
    public CourseResponse publish(AuthenticatedUser user, Long id) {
        Course course = find(id);
        CoursePolicy.assertCanManage(user, course);
        if (course.getStatus() == CourseStatus.PUBLISHED) {
            return toResponse(course);
        }
        if (course.getDescription() == null || course.getDescription().isBlank()) {
            throw AppException.badRequest("Khóa học cần có mô tả trước khi xuất bản");
        }
        if (lessons.countByCourseId(id) == 0) {
            throw AppException.badRequest("Khóa học cần ít nhất một chương có bài học trước khi xuất bản");
        }
        course.setStatus(CourseStatus.PUBLISHED);
        if (course.getPublishedAt() == null) {
            course.setPublishedAt(clock.instant());
        }
        course.setUpdatedAt(clock.instant());
        courses.save(course);
        outbox.enqueue(TOPIC_PUBLISHED, String.valueOf(id), "CoursePublished",
                new CoursePublishedEvent(id, course.getTitle(), course.getInstructorId()));
        evictAfterCommit(id);
        return toResponse(course);
    }

    @Transactional
    public CourseResponse archive(AuthenticatedUser user, Long id) {
        Course course = find(id);
        CoursePolicy.assertCanManage(user, course);
        course.setStatus(CourseStatus.ARCHIVED);
        course.setUpdatedAt(clock.instant());
        courses.save(course);
        evictAfterCommit(id);
        return toResponse(course);
    }

    /** Chỉ xóa được khóa DRAFT (chưa từng có học viên). Các bảng con xóa theo ON DELETE CASCADE. */
    @Transactional
    public void delete(AuthenticatedUser user, Long id) {
        Course course = find(id);
        CoursePolicy.assertCanManage(user, course);
        if (course.getStatus() != CourseStatus.DRAFT) {
            throw AppException.conflict("Chỉ xóa được khóa học ở trạng thái DRAFT, hãy lưu trữ (archive) thay thế");
        }
        courses.delete(course);
        evictAfterCommit(id);
    }

    @Transactional(readOnly = true)
    public CurriculumResponse curriculum(Long id, AuthenticatedUser user) {
        Course course = find(id);
        if (course.getStatus() != CourseStatus.PUBLISHED && !CoursePolicy.canManage(user, course)) {
            throw AppException.notFound("Khóa học", id);
        }
        List<Section> sectionList = sections.findByCourseIdOrderByPositionAscIdAsc(id);
        Map<Long, List<CurriculumResponse.LessonItem>> bySection = new HashMap<>();
        for (Lesson l : lessons.findByCourseIdOrderBySectionIdAscPositionAscIdAsc(id)) {
            bySection.computeIfAbsent(l.getSectionId(), k -> new ArrayList<>()).add(new CurriculumResponse.LessonItem(
                    l.getId(), l.getTitle(), l.getType(), l.getDurationMinutes(), l.getPosition(), l.isPreview()));
        }
        List<CurriculumResponse.SectionItem> items = sectionList.stream()
                .map(s -> new CurriculumResponse.SectionItem(s.getId(), s.getTitle(), s.getPosition(),
                        bySection.getOrDefault(s.getId(), List.of())))
                .toList();
        return new CurriculumResponse(id, items);
    }

    // ---------- nội bộ ----------
    @Transactional(readOnly = true)
    public CourseInternalResponse internalCourse(Long id) {
        Course course = find(id);
        return new CourseInternalResponse(course.getId(), course.getTitle(), course.getInstructorId(),
                course.getStatus(), lessons.countByCourseId(id));
    }

    @Transactional(readOnly = true)
    public List<LessonRefResponse> internalLessons(Long courseId) {
        find(courseId);
        return lessons.findByCourseIdOrderBySectionIdAscPositionAscIdAsc(courseId).stream()
                .map(l -> new LessonRefResponse(l.getId(), l.getCourseId(), l.getSectionId(), l.getTitle()))
                .toList();
    }

    @Transactional(readOnly = true)
    public LessonRefResponse internalLesson(Long lessonId) {
        Lesson l = lessons.findById(lessonId).orElseThrow(() -> AppException.notFound("Bài học", lessonId));
        return new LessonRefResponse(l.getId(), l.getCourseId(), l.getSectionId(), l.getTitle());
    }

    // ---------- helper ----------
    Course find(Long id) {
        return courses.findById(id).orElseThrow(() -> AppException.notFound("Khóa học", id));
    }

    private void requireCategory(Long categoryId) {
        if (categoryId != null && !categories.existsById(categoryId)) {
            throw AppException.badRequest("Danh mục không tồn tại: " + categoryId);
        }
    }

    private static Pageable pageable(int page, int size, Sort sort) {
        return PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), MAX_PAGE_SIZE), sort);
    }

    private CourseResponse toResponse(Course course) {
        String categoryName = course.getCategoryId() == null ? null
                : categories.findById(course.getCategoryId()).map(Category::getName).orElse(null);
        return CourseResponse.from(course, categoryName);
    }

    private PageResponse<CourseResponse> toPage(Page<Course> page) {
        Set<Long> categoryIds = page.getContent().stream().map(Course::getCategoryId)
                .filter(java.util.Objects::nonNull).collect(Collectors.toSet());
        Map<Long, String> names = new LinkedHashMap<>();
        categories.findAllById(categoryIds).forEach(c -> names.put(c.getId(), c.getName()));
        return PageResponse.of(page, c -> CourseResponse.from(c, names.get(c.getCategoryId())));
    }

    /** Xóa cache sau khi commit để request đọc đồng thời không nạp lại dữ liệu cũ. */
    private void evictAfterCommit(Long id) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    cache.evictCourse(id);
                }
            });
        } else {
            cache.evictCourse(id);
        }
    }
}
