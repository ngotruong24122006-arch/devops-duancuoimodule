package com.olp.assessmentservice.repository;

import com.olp.assessmentservice.domain.Attempt;
import com.olp.assessmentservice.domain.AttemptStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface AttemptRepository extends JpaRepository<Attempt, Long> {

    long countByAssessmentIdAndStudentId(Long assessmentId, Long studentId);

    boolean existsByAssessmentId(Long assessmentId);

    Optional<Attempt> findFirstByAssessmentIdAndStudentIdAndStatus(Long assessmentId, Long studentId,
                                                                   AttemptStatus status);

    Page<Attempt> findByStudentId(Long studentId, Pageable pageable);

    Page<Attempt> findByStudentIdAndAssessmentId(Long studentId, Long assessmentId, Pageable pageable);

    Page<Attempt> findByAssessmentId(Long assessmentId, Pageable pageable);

    @Query("select coalesce(max(a.attemptNo), 0) from Attempt a where a.assessmentId = :aid and a.studentId = :sid")
    int maxAttemptNo(@Param("aid") Long assessmentId, @Param("sid") Long studentId);
}
