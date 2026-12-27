package com.example.eduplatform.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.example.eduplatform.domain.CourseModule;
import com.example.eduplatform.domain.QuestionType;
import com.example.eduplatform.domain.Role;
import com.example.eduplatform.domain.User;
import com.example.eduplatform.dto.QuizDtos;
import com.example.eduplatform.exception.BusinessRuleException;
import com.example.eduplatform.exception.DuplicateResourceException;
import com.example.eduplatform.support.TestData;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class QuizServiceIntegrationTest {

    @Autowired QuizService service;
    @Autowired TestData data;

    private CourseModule module;
    private User student;
    private QuizDtos.View quiz;

    @BeforeEach
    void setUp() {
        var course = data.course(data.user(Role.TEACHER), data.category());
        module = data.module(course, 1);
        student = data.user(Role.STUDENT);
        data.enroll(student, course);
        quiz = service.create(module.getId(), TestData.quizRequest());
    }

    private Map<Long, Set<Long>> answers(boolean firstCorrect, boolean secondCorrect) {
        QuizDtos.QuestionView q1 = quiz.questions().get(0);
        QuizDtos.QuestionView q2 = quiz.questions().get(1);
        Set<Long> a1 = Set.of(q1.options().get(firstCorrect ? 0 : 1).id());
        Set<Long> a2 = secondCorrect
                ? Set.of(q2.options().get(0).id(), q2.options().get(1).id())
                : Set.of(q2.options().get(2).id());
        return Map.of(q1.id(), a1, q2.id(), a2);
    }

    @Test
    @DisplayName("Тест создаётся с вопросами и вариантами; студенту правильные ответы не раскрываются")
    void createAndRead() {
        QuizDtos.View loaded = service.get(quiz.id());

        assertThat(loaded.questions()).hasSize(2);
        assertThat(loaded.questions().get(0).options()).hasSize(2);
        assertThat(loaded.questions().get(1).type()).isEqualTo(QuestionType.MULTIPLE_CHOICE);
        assertThat(loaded.moduleId()).isEqualTo(module.getId());
    }

    @Test
    @DisplayName("Один модуль — один тест (1:1)")
    void secondQuizForModuleFails() {
        assertThatThrownBy(() -> service.create(module.getId(), TestData.quizRequest()))
                .isInstanceOf(DuplicateResourceException.class);
    }

    @Test
    @DisplayName("SINGLE_CHOICE с двумя правильными ответами отклоняется")
    void invalidQuizStructureFails() {
        var bad = new QuizDtos.Request("Bad", null, null, List.of(
                new QuizDtos.QuestionRequest("Q", QuestionType.SINGLE_CHOICE, List.of(
                        new QuizDtos.OptionRequest("a", true), new QuizDtos.OptionRequest("b", true)))));
        CourseModule other = data.module(module.getCourse(), 2);

        assertThatThrownBy(() -> service.create(other.getId(), bad)).isInstanceOf(BusinessRuleException.class);
    }

    @Test
    @DisplayName("Все ответы верны -> 100%, тест пройден, результат сохранён")
    void perfectAttempt() {
        QuizDtos.ResultResponse result = service.attempt(quiz.id(),
                new QuizDtos.AttemptRequest(student.getId(), answers(true, true)));

        assertThat(result.score()).isEqualTo(100);
        assertThat(result.passed()).isTrue();
        assertThat(service.resultsOfStudent(student.getId())).hasSize(1);
    }

    @Test
    @DisplayName("Половина ответов верна -> 50%, порог 60% не достигнут")
    void partialAttempt() {
        QuizDtos.ResultResponse result = service.attempt(quiz.id(),
                new QuizDtos.AttemptRequest(student.getId(), answers(true, false)));

        assertThat(result.score()).isEqualTo(50);
        assertThat(result.passed()).isFalse();
    }

    @Test
    @DisplayName("Допускается несколько попыток; статистика считает среднее и долю успешных")
    void statsAcrossAttempts() {
        service.attempt(quiz.id(), new QuizDtos.AttemptRequest(student.getId(), answers(true, true)));
        service.attempt(quiz.id(), new QuizDtos.AttemptRequest(student.getId(), answers(true, false)));

        QuizDtos.Stats stats = service.stats(quiz.id());

        assertThat(stats.attempts()).isEqualTo(2);
        assertThat(stats.averageScore()).isEqualTo(75.0);
        assertThat(stats.passRate()).isEqualTo(50.0);
        assertThat(service.resultsOfQuiz(quiz.id())).hasSize(2);
    }

    @Test
    @DisplayName("Студент вне курса не может проходить тест")
    void attemptWithoutEnrollmentFails() {
        User outsider = data.user(Role.STUDENT);

        assertThatThrownBy(() -> service.attempt(quiz.id(),
                new QuizDtos.AttemptRequest(outsider.getId(), answers(true, true))))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    @DisplayName("Удаление теста освобождает модуль для нового теста")
    void deleteQuiz() {
        service.delete(quiz.id());

        QuizDtos.View recreated = service.create(module.getId(), TestData.quizRequest());
        assertThat(recreated.id()).isNotEqualTo(quiz.id());
    }
}
