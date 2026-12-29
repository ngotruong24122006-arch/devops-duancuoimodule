package com.olp.assessmentservice.repository;

import com.olp.assessmentservice.domain.Assessment;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface AssessmentRepository extends JpaRepository<Assessment, Long> {

    List<Assessment> findByCourseIdOrderByIdAsc(Long courseId);

    List<Assessment> findByCourseIdAndPublishedTrueOrderByIdAsc(Long courseId);

    /** Khóa dòng để hai request "bắt đầu làm bài" đồng thời không vượt quá số lần làm tối đa. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from Assessment a where a.id = :id")
    Optional<Assessment> findForUpdate(@Param("id") Long id);
}
