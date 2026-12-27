package com.example.eduplatform.service;

import com.example.eduplatform.domain.AnswerOption;
import com.example.eduplatform.domain.Question;
import com.example.eduplatform.domain.Quiz;
import com.example.eduplatform.exception.BusinessRuleException;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Чистая логика подсчёта результата теста (без обращений к БД, легко тестируется модульно).
 * Вопрос засчитывается, только если выбранное множество вариантов в точности совпадает с правильным.
 */
public final class QuizScorer {

    private QuizScorer() {
    }

    /** @return процент правильно отвеченных вопросов, 0..100 */
    public static int score(Quiz quiz, Map<Long, Set<Long>> answers) {
        Set<Long> questionIds = quiz.getQuestions().stream().map(Question::getId).collect(Collectors.toSet());
        for (Long answeredQuestion : answers.keySet()) {
            if (!questionIds.contains(answeredQuestion)) {
                throw new BusinessRuleException("Question " + answeredQuestion + " does not belong to the quiz");
            }
        }

        int total = quiz.getQuestions().size();
        if (total == 0) {
            return 0;
        }
        int correct = 0;
        for (Question question : quiz.getQuestions()) {
            Set<Long> selected = answers.getOrDefault(question.getId(), Set.of());
            Set<Long> allOptionIds = question.getOptions().stream().map(AnswerOption::getId).collect(Collectors.toSet());
            if (!allOptionIds.containsAll(selected)) {
                throw new BusinessRuleException("Unknown answer option for question " + question.getId());
            }
            Set<Long> expected = question.getOptions().stream()
                    .filter(AnswerOption::isCorrect)
                    .map(AnswerOption::getId)
                    .collect(Collectors.toCollection(HashSet::new));
            if (expected.equals(new HashSet<>(selected))) {
                correct++;
            }
        }
        return (int) Math.round(100.0 * correct / total);
    }
}
