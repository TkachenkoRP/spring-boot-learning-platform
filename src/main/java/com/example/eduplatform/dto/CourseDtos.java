package com.example.eduplatform.dto;

import com.example.eduplatform.domain.Category;
import com.example.eduplatform.domain.Course;
import com.example.eduplatform.domain.CourseModule;
import com.example.eduplatform.domain.Lesson;
import com.example.eduplatform.domain.Tag;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.Positive;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;

public final class CourseDtos {

    private CourseDtos() {
    }

    public record Request(
            @NotBlank @Size(max = 200) String title,
            @Size(max = 4000) String description,
            @Positive Integer duration,
            LocalDate startDate,
            @NotNull Long categoryId,
            @NotNull Long teacherId,
            Set<Long> tagIds) {
    }

    public record Summary(
            Long id,
            String title,
            String description,
            Integer duration,
            LocalDate startDate,
            Long categoryId,
            String categoryName,
            Long teacherId,
            String teacherName,
            List<String> tags) {

        public static Summary from(Course c) {
            Category cat = c.getCategory();
            return new Summary(
                    c.getId(),
                    c.getTitle(),
                    c.getDescription(),
                    c.getDuration(),
                    c.getStartDate(),
                    cat == null ? null : cat.getId(),
                    cat == null ? null : cat.getName(),
                    c.getTeacher().getId(),
                    c.getTeacher().getName(),
                    c.getTags().stream().map(Tag::getName).sorted().toList());
        }
    }

    public record Details(Summary course, List<ModuleView> modules) {

        public static Details from(Course c) {
            return new Details(Summary.from(c), c.getModules().stream().map(ModuleView::from).toList());
        }
    }

    public record ModuleRequest(
            @NotBlank @Size(max = 200) String title,
            @NotNull @PositiveOrZero Integer orderIndex,
            @Size(max = 2000) String description) {
    }

    public record ModuleView(
            Long id, String title, Integer orderIndex, String description, Long quizId, List<LessonView> lessons) {

        public static ModuleView from(CourseModule m) {
            return new ModuleView(
                    m.getId(),
                    m.getTitle(),
                    m.getOrderIndex(),
                    m.getDescription(),
                    m.getQuiz() == null ? null : m.getQuiz().getId(),
                    m.getLessons().stream().map(LessonView::from).toList());
        }
    }

    public record LessonRequest(
            @NotBlank @Size(max = 200) String title,
            @Size(max = 10000) String content,
            @Size(max = 500) String videoUrl) {
    }

    public record LessonView(Long id, Long moduleId, String title, String content, String videoUrl) {

        public static LessonView from(Lesson l) {
            return new LessonView(l.getId(), l.getModule().getId(), l.getTitle(), l.getContent(), l.getVideoUrl());
        }
    }
}
