package com.olp.courseservice.service;

import com.olp.common.web.api.ApiResponse;
import com.olp.common.web.exception.AppException;
import com.olp.common.web.security.AuthenticatedUser;
import com.olp.courseservice.client.EnrollmentClient;
import com.olp.courseservice.domain.Course;
import com.olp.courseservice.domain.CourseStatus;
import com.olp.courseservice.domain.Lesson;
import com.olp.courseservice.domain.Material;
import com.olp.courseservice.domain.Section;
import com.olp.courseservice.dto.AccessResponse;
import com.olp.courseservice.dto.LessonRequest;
import com.olp.courseservice.dto.LessonResponse;
import com.olp.courseservice.dto.MaterialRequest;
import com.olp.courseservice.dto.MaterialResponse;
import com.olp.courseservice.dto.SectionRequest;
import com.olp.courseservice.dto.SectionResponse;
import com.olp.courseservice.repository.LessonRepository;
import com.olp.courseservice.repository.MaterialRepository;
import com.olp.courseservice.repository.SectionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.util.List;

/** Chương, bài học, tài liệu. Mọi thao tác ghi yêu cầu là chủ sở hữu khóa học (hoặc ADMIN). */
@Service
public class ContentService {

    private final CourseService courseService;
    private final SectionRepository sections;
    private final LessonRepository lessons;
    private final MaterialRepository materials;
    private final EnrollmentClient enrollmentClient;
    private final Clock clock;

    public ContentService(CourseService courseService, SectionRepository sections, LessonRepository lessons,
                          MaterialRepository materials, EnrollmentClient enrollmentClient, Clock clock) {
        this.courseService = courseService;
        this.sections = sections;
        this.lessons = lessons;
        this.materials = materials;
        this.enrollmentClient = enrollmentClient;
        this.clock = clock;
    }

    // ---------- Section ----------
    @Transactional
    public SectionResponse addSection(AuthenticatedUser user, Long courseId, SectionRequest req) {
        Course course = courseService.find(courseId);
        CoursePolicy.assertCanManage(user, course);
        Section section = new Section();
        section.setCourseId(courseId);
        section.setTitle(req.title().trim());
        section.setPosition(req.position() != null ? req.position() : sections.maxPosition(courseId) + 1);
        return SectionResponse.from(sections.save(section));
    }

    @Transactional
    public SectionResponse updateSection(AuthenticatedUser user, Long id, SectionRequest req) {
        Section section = findSection(id);
        CoursePolicy.assertCanManage(user, courseService.find(section.getCourseId()));
        section.setTitle(req.title().trim());
        if (req.position() != null) {
            section.setPosition(req.position());
        }
        return SectionResponse.from(sections.save(section));
    }

    @Transactional
    public void deleteSection(AuthenticatedUser user, Long id) {
        Section section = findSection(id);
        Course course = courseService.find(section.getCourseId());
        CoursePolicy.assertCanManage(user, course);
        sections.delete(section);
    }

    // ---------- Lesson ----------
    @Transactional
    public LessonResponse addLesson(AuthenticatedUser user, Long sectionId, LessonRequest req) {
        Section section = findSection(sectionId);
        CoursePolicy.assertCanManage(user, courseService.find(section.getCourseId()));
        Lesson lesson = new Lesson();
        lesson.setSectionId(sectionId);
        lesson.setCourseId(section.getCourseId());
        lesson.setCreatedAt(clock.instant());
        apply(lesson, req, lessons.maxPosition(sectionId) + 1);
        return LessonResponse.from(lessons.save(lesson));
    }

    @Transactional
    public LessonResponse updateLesson(AuthenticatedUser user, Long id, LessonRequest req) {
        Lesson lesson = findLesson(id);
        CoursePolicy.assertCanManage(user, courseService.find(lesson.getCourseId()));
        apply(lesson, req, lesson.getPosition());
        return LessonResponse.from(lessons.save(lesson));
    }

    @Transactional
    public void deleteLesson(AuthenticatedUser user, Long id) {
        Lesson lesson = findLesson(id);
        CoursePolicy.assertCanManage(user, courseService.find(lesson.getCourseId()));
        lessons.delete(lesson);
    }

    /** Xem nội dung bài học: chủ sở hữu/ADMIN, bài xem thử, hoặc học viên đã ghi danh. */
    @Transactional(readOnly = true)
    public LessonResponse getLesson(AuthenticatedUser user, Long id) {
        Lesson lesson = findLesson(id);
        assertCanView(user, lesson);
        return LessonResponse.from(lesson);
    }

    // ---------- Material ----------
    @Transactional(readOnly = true)
    public List<MaterialResponse> listMaterials(AuthenticatedUser user, Long lessonId) {
        Lesson lesson = findLesson(lessonId);
        assertCanView(user, lesson);
        return materials.findByLessonIdOrderByIdAsc(lessonId).stream().map(MaterialResponse::from).toList();
    }

    @Transactional
    public MaterialResponse addMaterial(AuthenticatedUser user, Long lessonId, MaterialRequest req) {
        Lesson lesson = findLesson(lessonId);
        CoursePolicy.assertCanManage(user, courseService.find(lesson.getCourseId()));
        Material material = new Material();
        material.setLessonId(lessonId);
        material.setName(req.name().trim());
        material.setUrl(req.url());
        material.setCreatedAt(clock.instant());
        return MaterialResponse.from(materials.save(material));
    }

    @Transactional
    public void deleteMaterial(AuthenticatedUser user, Long id) {
        Material material = materials.findById(id).orElseThrow(() -> AppException.notFound("Tài liệu", id));
        Lesson lesson = findLesson(material.getLessonId());
        CoursePolicy.assertCanManage(user, courseService.find(lesson.getCourseId()));
        materials.delete(material);
    }

    // ---------- helper ----------
    private void assertCanView(AuthenticatedUser user, Lesson lesson) {
        Course course = courseService.find(lesson.getCourseId());
        if (CoursePolicy.canManage(user, course)) {
            return;
        }
        if (course.getStatus() == CourseStatus.DRAFT) {
            throw AppException.notFound("Bài học", lesson.getId());
        }
        if (lesson.isPreview() && course.getStatus() == CourseStatus.PUBLISHED) {
            return;
        }
        if (!user.hasRole("STUDENT")) {
            throw AppException.forbidden("Bạn không có quyền xem nội dung bài học này");
        }
        ApiResponse<AccessResponse> response = enrollmentClient.access(user.id(), course.getId());
        if (response == null || response.data() == null || !response.data().allowed()) {
            throw AppException.forbidden("Bạn cần ghi danh khóa học để xem bài học này");
        }
    }

    private void apply(Lesson lesson, LessonRequest req, int defaultPosition) {
        lesson.setTitle(req.title().trim());
        lesson.setType(req.type());
        lesson.setContent(req.content());
        lesson.setVideoUrl(req.videoUrl());
        lesson.setDurationMinutes(req.durationMinutes() == null ? 0 : req.durationMinutes());
        lesson.setPosition(req.position() != null ? req.position() : defaultPosition);
        lesson.setPreview(Boolean.TRUE.equals(req.preview()));
        lesson.setUpdatedAt(clock.instant());
    }

    private Section findSection(Long id) {
        return sections.findById(id).orElseThrow(() -> AppException.notFound("Chương", id));
    }

    private Lesson findLesson(Long id) {
        return lessons.findById(id).orElseThrow(() -> AppException.notFound("Bài học", id));
    }
}
