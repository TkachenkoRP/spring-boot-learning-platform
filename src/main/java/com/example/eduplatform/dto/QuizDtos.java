package com.example.eduplatform.dto;

import com.example.eduplatform.domain.AnswerOption;
import com.example.eduplatform.domain.Question;
import com.example.eduplatform.domain.QuestionType;
import com.example.eduplatform.domain.Quiz;
import com.example.eduplatform.domain.QuizSubmission;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class QuizDtos {

    private QuizDtos() {
    }

    public record OptionRequest(@NotBlank @Size(max = 1000) String text, boolean correct) {
    }

    public record QuestionRequest(
            @NotBlank @Size(max = 2000) String text,
            @NotNull QuestionType type,
            @NotEmpty @Valid List<OptionRequest> options) {
    }

    public record Request(
            @NotBlank @Size(max = 200) String title,
            @Positive Integer timeLimit,
            @Min(0) @Max(100) Integer passingScore,
            @NotEmpty @Valid List<QuestionRequest> questions) {
    }

    /** Представление теста для студента: без признака правильности ответов. */
    public record OptionView(Long id, String text) {

        public static OptionView from(AnswerOption o) {
            return new OptionView(o.getId(), o.getText());
        }
    }

    public record QuestionView(Long id, String text, QuestionType type, List<OptionView> options) {

        public static QuestionView from(Question q) {
            return new QuestionView(
                    q.getId(), q.getText(), q.getType(), q.getOptions().stream().map(OptionView::from).toList());
        }
    }

    public record View(
            Long id,
            Long moduleId,
            String title,
            Integer timeLimit,
            Integer passingScore,
            List<QuestionView> questions) {

        public static View from(Quiz quiz) {
            return new View(
                    quiz.getId(),
                    quiz.getModule().getId(),
                    quiz.getTitle(),
                    quiz.getTimeLimit(),
                    quiz.getPassingScore(),
                    quiz.getQuestions().stream().map(QuestionView::from).toList());
        }
    }

    /** answers: идентификатор вопроса -> выбранные идентификаторы вариантов. */
    public record AttemptRequest(@NotNull Long studentId, @NotNull Map<Long, Set<Long>> answers) {
    }

    public record ResultResponse(
            Long id,
            Long quizId,
            String quizTitle,
            Long studentId,
            String studentName,
            Integer score,
            boolean passed,
            LocalDateTime takenAt) {

        public static ResultResponse from(QuizSubmission s) {
            return new ResultResponse(
                    s.getId(),
                    s.getQuiz().getId(),
                    s.getQuiz().getTitle(),
                    s.getStudent().getId(),
                    s.getStudent().getName(),
                    s.getScore(),
                    s.isPassed(),
                    s.getTakenAt());
        }
    }

    public record Stats(Long quizId, int attempts, double averageScore, double passRate) {
    }
}
