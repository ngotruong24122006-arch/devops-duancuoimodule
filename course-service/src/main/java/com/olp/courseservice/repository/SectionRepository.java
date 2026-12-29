package com.olp.courseservice.repository;

import com.olp.courseservice.domain.Section;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface SectionRepository extends JpaRepository<Section, Long> {

    List<Section> findByCourseIdOrderByPositionAscIdAsc(Long courseId);

    @Query("select coalesce(max(s.position), 0) from Section s where s.courseId = :courseId")
    int maxPosition(@Param("courseId") Long courseId);
}
