package com.olp.progressservice.repository;

import com.olp.progressservice.domain.CourseProgress;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface CourseProgressRepository extends JpaRepository<CourseProgress, Long> {

    Optional<CourseProgress> findByStudentIdAndCourseId(Long studentId, Long courseId);

    /** Khóa dòng khi cập nhật để hai lần hoàn thành bài học đồng thời không ghi đè lẫn nhau. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from CourseProgress c where c.studentId = :studentId and c.courseId = :courseId")
    Optional<CourseProgress> findForUpdate(@Param("studentId") Long studentId, @Param("courseId") Long courseId);

    /** Tạo dòng tiến độ nếu chưa có mà không lỗi khi consumer Kafka và request API chạy đồng thời. */
    @Modifying(flushAutomatically = true)
    @Query(value = "insert into course_progress (student_id, course_id, total_lessons, completed_lessons, "
            + "percent_complete, started_at, last_activity_at) values (:studentId, :courseId, 0, 0, 0, :now, :now) "
            + "on conflict (student_id, course_id) do nothing", nativeQuery = true)
    int insertIfAbsent(@Param("studentId") Long studentId, @Param("courseId") Long courseId,
                       @Param("now") java.time.Instant now);

    Page<CourseProgress> findByStudentId(Long studentId, Pageable pageable);
}
