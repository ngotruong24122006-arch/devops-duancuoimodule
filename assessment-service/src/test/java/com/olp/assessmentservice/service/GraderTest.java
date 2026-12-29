package com.olp.assessmentservice.service;

import com.olp.assessmentservice.service.Grader.QuestionKey;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class GraderTest {

    private final List<QuestionKey> keys = List.of(
            new QuestionKey(1L, 10, Set.of(11L, 12L, 13L), Set.of(12L)),
            new QuestionKey(2L, 20, Set.of(21L, 22L, 23L), Set.of(21L, 23L)));

    @Test
    void allCorrectGivesFullScoreAndPasses() {
        var r = Grader.grade(keys, Map.of(1L, Set.of(12L), 2L, Set.of(21L, 23L)), 60);
        assertThat(r.score()).isEqualTo(30);
        assertThat(r.maxScore()).isEqualTo(30);
        assertThat(r.percent()).isEqualTo(100);
        assertThat(r.passed()).isTrue();
    }

    @Test
    void multipleChoiceIsAllOrNothing() {
        var partial = Grader.grade(keys, Map.of(1L, Set.of(12L), 2L, Set.of(21L)), 60);
        assertThat(partial.score()).isEqualTo(10);
        var extra = Grader.grade(keys, Map.of(1L, Set.of(12L), 2L, Set.of(21L, 22L, 23L)), 60);
        assertThat(extra.score()).isEqualTo(10);
    }

    @Test
    void blankAndForeignOptionIdsAreWrong() {
        var r = Grader.grade(keys, Map.of(1L, Set.of(99L)), 60);
        assertThat(r.score()).isZero();
        assertThat(r.percent()).isZero();
        assertThat(r.passed()).isFalse();
        assertThat(r.questions()).hasSize(2);
    }

    @Test
    void passingThresholdIsInclusive() {
        var r = Grader.grade(keys, Map.of(2L, Set.of(21L, 23L)), 66);
        assertThat(r.percent()).isEqualTo(66);
        assertThat(r.passed()).isTrue();
        assertThat(Grader.grade(keys, Map.of(2L, Set.of(21L, 23L)), 67).passed()).isFalse();
    }

    @Test
    void emptyAssessmentNeverPasses() {
        var r = Grader.grade(List.of(), Map.of(), 1);
        assertThat(r.maxScore()).isZero();
        assertThat(r.passed()).isFalse();
    }
}
