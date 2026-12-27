package com.example.eduplatform.dto;

import com.example.eduplatform.domain.Enrollment;
import com.example.eduplatform.domain.EnrollmentStatus;
import java.time.LocalDate;

public final class EnrollmentDtos {

    private EnrollmentDtos() {
    }

    public record Response(
            Long id,
            Long userId,
            String userName,
            Long courseId,
            String courseTitle,
            LocalDate enrollDate,
            EnrollmentStatus status) {

        public static Response from(Enrollment e) {
            return new Response(
                    e.getId(),
                    e.getUser().getId(),
                    e.getUser().getName(),
                    e.getCourse().getId(),
                    e.getCourse().getTitle(),
                    e.getEnrollDate(),
                    e.getStatus());
        }
    }
}
