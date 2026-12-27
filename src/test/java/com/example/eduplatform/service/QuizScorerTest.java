package com.example.eduplatform.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.example.eduplatform.domain.AnswerOption;
import com.example.eduplatform.domain.Question;
import com.example.eduplatform.domain.QuestionType;
import com.example.eduplatform.domain.Quiz;
import com.example.eduplatform.exception.BusinessRuleException;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Модульные тесты чистой логики подсчёта баллов (без Spring и БД). */
class QuizScorerTest {

    private Quiz quiz;

    @BeforeEach
    void buildQuiz() {
        quiz = new Quiz();
        // Q1 (id 1): правильный вариант 11; Q2 (id 2): правильные 21 и 22
        quiz.addQuestion(question(1L, QuestionType.SINGLE_CHOICE, option(11L, true), option(12L, false)));
        quiz.addQuestion(question(2L, QuestionType.MULTIPLE_CHOICE, option(21L, true), option(22L, true), option(23L, false)));
    }

    private static Question question(Long id, QuestionType type, AnswerOption... options) {
        Question question = new Question();
        question.setId(id);
        question.setType(type);
        question.setText("Q" + id);
        for (AnswerOption option : options) {
            question.addOption(option);
        }
        return question;
    }

    private static AnswerOption option(Long id, boolean correct) {
        AnswerOption option = new AnswerOption();
        option.setId(id);
        option.setText("opt" + id);
        option.setCorrect(correct);
        return option;
    }

    @Test
    @DisplayName("Все ответы верны -> 100")
    void allCorrect() {
        assertThat(QuizScorer.score(quiz, Map.of(1L, Set.of(11L), 2L, Set.of(21L, 22L)))).isEqualTo(100);
    }

    @Test
    @DisplayName("Один из двух вопросов верен -> 50")
    void halfCorrect() {
        assertThat(QuizScorer.score(quiz, Map.of(1L, Set.of(11L), 2L, Set.of(23L)))).isEqualTo(50);
    }

    @Test
    @DisplayName("Multiple choice: неполный набор ответов не засчитывается")
    void partialMultipleChoiceIsWrong() {
        assertThat(QuizScorer.score(quiz, Map.of(1L, Set.of(11L), 2L, Set.of(21L)))).isEqualTo(50);
    }

    @Test
    @DisplayName("Multiple choice: лишний вариант делает ответ неверным")
    void extraOptionIsWrong() {
        assertThat(QuizScorer.score(quiz, Map.of(1L, Set.of(11L), 2L, Set.of(21L, 22L, 23L)))).isEqualTo(50);
    }

    @Test
    @DisplayName("Без ответов -> 0")
    void noAnswers() {
        assertThat(QuizScorer.score(quiz, Map.of())).isZero();
    }

    @Test
    @DisplayName("Ответ на чужой вопрос отклоняется")
    void foreignQuestionRejected() {
        assertThatThrownBy(() -> QuizScorer.score(quiz, Map.of(99L, Set.of(1L))))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    @DisplayName("Несуществующий вариант ответа отклоняется")
    void unknownOptionRejected() {
        assertThatThrownBy(() -> QuizScorer.score(quiz, Map.of(1L, Set.of(999L))))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    @DisplayName("Округление: 1 из 3 -> 33")
    void rounding() {
        Quiz three = new Quiz();
        for (long i = 1; i <= 3; i++) {
            three.addQuestion(question(i, QuestionType.SINGLE_CHOICE, option(i * 10, true), option(i * 10 + 1, false)));
        }
        assertThat(QuizScorer.score(three, Map.of(1L, Set.of(10L), 2L, Set.of(21L), 3L, Set.of(31L)))).isEqualTo(33);
    }
}
