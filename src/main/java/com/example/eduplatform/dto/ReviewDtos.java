package com.example.eduplatform.dto;

import com.example.eduplatform.domain.CourseReview;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDateTime;
import java.util.List;

public final class ReviewDtos {

    private ReviewDtos() {
    }

    public record Request(
            @NotNull Long studentId,
            @NotNull @Min(1) @Max(5) Integer rating,
            @Size(max = 4000) String comment) {
    }

    public record Response(
            Long id,
            Long courseId,
            Long studentId,
            String studentName,
            Integer rating,
            String comment,
            LocalDateTime createdAt) {

        public static Response from(CourseReview r) {
            return new Response(
                    r.getId(),
                    r.getCourse().getId(),
                    r.getStudent().getId(),
                    r.getStudent().getName(),
                    r.getRating(),
                    r.getComment(),
                    r.getCreatedAt());
        }
    }

    public record CourseReviews(Double averageRating, int count, List<Response> reviews) {
    }
}
