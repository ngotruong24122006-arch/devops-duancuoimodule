package com.olp.assessmentservice.repository;

import com.olp.assessmentservice.domain.Question;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface QuestionRepository extends JpaRepository<Question, Long> {

    List<Question> findByAssessmentIdOrderByPositionAscIdAsc(Long assessmentId);

    long countByAssessmentId(Long assessmentId);

    @Query("select coalesce(max(q.position), 0) from Question q where q.assessmentId = :assessmentId")
    int maxPosition(@Param("assessmentId") Long assessmentId);
}
