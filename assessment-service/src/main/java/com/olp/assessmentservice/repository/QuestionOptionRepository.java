package com.olp.assessmentservice.repository;

import com.olp.assessmentservice.domain.QuestionOption;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface QuestionOptionRepository extends JpaRepository<QuestionOption, Long> {

    List<QuestionOption> findByQuestionIdInOrderByIdAsc(Collection<Long> questionIds);

    List<QuestionOption> findByQuestionIdOrderByIdAsc(Long questionId);

    @Modifying
    @Query("delete from QuestionOption o where o.questionId = :questionId")
    void deleteByQuestionId(@Param("questionId") Long questionId);
}
