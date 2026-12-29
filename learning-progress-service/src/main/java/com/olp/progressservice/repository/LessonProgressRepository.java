package com.olp.progressservice.repository;

import com.olp.progressservice.domain.LessonProgress;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface LessonProgressRepository extends JpaRepository<LessonProgress, Long> {

    Optional<LessonProgress> findByStudentIdAndLessonId(Long studentId, Long lessonId);

    @Query("select count(p) from LessonProgress p where p.studentId = :studentId and p.courseId = :courseId "
            + "and p.completedAt is not null")
    long countCompleted(@Param("studentId") Long studentId, @Param("courseId") Long courseId);

    @Query("select p.lessonId from LessonProgress p where p.studentId = :studentId and p.courseId = :courseId "
            + "and p.completedAt is not null order by p.lessonId")
    List<Long> completedLessonIds(@Param("studentId") Long studentId, @Param("courseId") Long courseId);
}
