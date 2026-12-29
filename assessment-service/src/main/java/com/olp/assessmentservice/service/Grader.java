package com.olp.assessmentservice.service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Chấm điểm thuần logic (không phụ thuộc Spring/DB).
 * Mỗi câu chấm kiểu "tất cả hoặc không": tập lựa chọn của học viên phải đúng bằng tập đáp án đúng mới được điểm.
 * Câu bỏ trống hoặc chọn id không thuộc câu hỏi coi là sai.
 */
public final class Grader {

    public record QuestionKey(Long questionId, int points, Set<Long> allOptionIds, Set<Long> correctOptionIds) {
    }

    public record QuestionResult(Long questionId, Set<Long> selected, boolean correct, int pointsAwarded) {
    }

    public record Result(List<QuestionResult> questions, int score, int maxScore, int percent, boolean passed) {
    }

    private Grader() {
    }

    public static Result grade(List<QuestionKey> keys, Map<Long, Set<Long>> answers, int passingPercent) {
        List<QuestionResult> results = new ArrayList<>();
        int score = 0;
        int max = 0;
        for (QuestionKey key : keys) {
            max += key.points();
            Set<Long> selected = answers.getOrDefault(key.questionId(), Collections.emptySet());
            boolean valid = key.allOptionIds().containsAll(selected);
            boolean correct = valid && !selected.isEmpty() && selected.equals(key.correctOptionIds());
            int awarded = correct ? key.points() : 0;
            score += awarded;
            results.add(new QuestionResult(key.questionId(), selected, correct, awarded));
        }
        int percent = max == 0 ? 0 : (int) ((long) score * 100 / max);
        return new Result(results, score, max, percent, max > 0 && percent >= passingPercent);
    }
}
