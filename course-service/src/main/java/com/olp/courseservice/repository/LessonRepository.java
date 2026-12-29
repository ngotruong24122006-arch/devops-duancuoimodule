package com.olp.courseservice.repository;

import com.olp.courseservice.domain.Lesson;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface LessonRepository extends JpaRepository<Lesson, Long> {

    List<Lesson> findByCourseIdOrderBySectionIdAscPositionAscIdAsc(Long courseId);

    long countByCourseId(Long courseId);

    @Query("select coalesce(max(l.position), 0) from Lesson l where l.sectionId = :sectionId")
    int maxPosition(@Param("sectionId") Long sectionId);
}
