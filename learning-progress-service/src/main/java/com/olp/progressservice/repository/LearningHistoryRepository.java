package com.olp.progressservice.repository;

import com.olp.progressservice.domain.LearningHistory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LearningHistoryRepository extends JpaRepository<LearningHistory, Long> {

    Page<LearningHistory> findByStudentId(Long studentId, Pageable pageable);

    Page<LearningHistory> findByStudentIdAndCourseId(Long studentId, Long courseId, Pageable pageable);
}
