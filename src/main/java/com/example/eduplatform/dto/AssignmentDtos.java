package com.example.eduplatform.dto;

import com.example.eduplatform.domain.Assignment;
import com.example.eduplatform.domain.Submission;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.time.LocalDateTime;

public final class AssignmentDtos {

    private AssignmentDtos() {
    }

    public record Request(
            @NotBlank @Size(max = 200) String title,
            @Size(max = 4000) String description,
            LocalDateTime dueDate,
            @NotNull @Positive Integer maxScore) {
    }

    public record Response(
            Long id, Long lessonId, String title, String description, LocalDateTime dueDate, Integer maxScore) {

        public static Response from(Assignment a) {
            return new Response(
                    a.getId(), a.getLesson().getId(), a.getTitle(), a.getDescription(), a.getDueDate(), a.getMaxScore());
        }
    }

    public record SubmitRequest(@NotNull Long studentId, @NotBlank @Size(max = 10000) String content) {
    }

    public record GradeRequest(@NotNull @PositiveOrZero Integer score, @Size(max = 4000) String feedback) {
    }

    public record SubmissionResponse(
            Long id,
            Long assignmentId,
            String assignmentTitle,
            Long studentId,
            String studentName,
            LocalDateTime submittedAt,
            String content,
            Integer score,
            String feedback) {

        public static SubmissionResponse from(Submission s) {
            return new SubmissionResponse(
                    s.getId(),
                    s.getAssignment().getId(),
                    s.getAssignment().getTitle(),
                    s.getStudent().getId(),
                    s.getStudent().getName(),
                    s.getSubmittedAt(),
                    s.getContent(),
                    s.getScore(),
                    s.getFeedback());
        }
    }

    /** Задание глазами студента: с признаком, сдано ли решение, и оценкой. */
    public record StudentAssignmentView(
            Long assignmentId,
            String title,
            Long courseId,
            String courseTitle,
            LocalDateTime dueDate,
            Integer maxScore,
            boolean submitted,
            Long submissionId,
            Integer score,
            String feedback) {
    }
}
