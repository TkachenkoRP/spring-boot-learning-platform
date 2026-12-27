package com.example.eduplatform.service;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.example.eduplatform.domain.QuestionType;
import com.example.eduplatform.dto.QuizDtos;
import com.example.eduplatform.exception.BusinessRuleException;
import com.example.eduplatform.support.TestData;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class QuizRequestValidatorTest {

    private static QuizDtos.Request quizWith(QuizDtos.QuestionRequest... questions) {
        return new QuizDtos.Request("Quiz", null, null, List.of(questions));
    }

    private static QuizDtos.OptionRequest opt(boolean correct) {
        return new QuizDtos.OptionRequest("option", correct);
    }

    @Test
    @DisplayName("Корректный тест проходит проверку")
    void validQuiz() {
        assertThatCode(() -> QuizRequestValidator.validate(TestData.quizRequest())).doesNotThrowAnyException();
    }

    @Test
    @DisplayName("Меньше двух вариантов — ошибка")
    void tooFewOptions() {
        var request = quizWith(new QuizDtos.QuestionRequest("Q", QuestionType.SINGLE_CHOICE, List.of(opt(true))));

        assertThatThrownBy(() -> QuizRequestValidator.validate(request))
                .isInstanceOf(BusinessRuleException.class).hasMessageContaining("at least 2 options");
    }

    @Test
    @DisplayName("SINGLE_CHOICE требует ровно один правильный ответ")
    void singleChoiceNeedsExactlyOneCorrect() {
        var none = quizWith(new QuizDtos.QuestionRequest("Q", QuestionType.SINGLE_CHOICE, List.of(opt(false), opt(false))));
        var two = quizWith(new QuizDtos.QuestionRequest("Q", QuestionType.SINGLE_CHOICE, List.of(opt(true), opt(true))));

        assertThatThrownBy(() -> QuizRequestValidator.validate(none)).isInstanceOf(BusinessRuleException.class);
        assertThatThrownBy(() -> QuizRequestValidator.validate(two)).isInstanceOf(BusinessRuleException.class);
    }

    @Test
    @DisplayName("MULTIPLE_CHOICE требует хотя бы один правильный ответ")
    void multipleChoiceNeedsAtLeastOneCorrect() {
        var request = quizWith(new QuizDtos.QuestionRequest("Q", QuestionType.MULTIPLE_CHOICE, List.of(opt(false), opt(false))));

        assertThatThrownBy(() -> QuizRequestValidator.validate(request)).isInstanceOf(BusinessRuleException.class);
    }
}
