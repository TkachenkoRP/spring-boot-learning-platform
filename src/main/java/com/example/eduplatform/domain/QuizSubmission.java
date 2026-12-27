package com.example.eduplatform.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Результат одной попытки прохождения теста (попыток может быть несколько). */
@Entity
@Table(name = "quiz_submission")
@Getter
@Setter
@NoArgsConstructor
public class QuizSubmission extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "quiz_id", nullable = false)
    private Quiz quiz;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "student_id", nullable = false)
    private User student;

    /** Процент правильных ответов, 0..100. */
    @Column(nullable = false)
    private Integer score;

    @Column(nullable = false)
    private boolean passed;

    @Column(name = "taken_at", nullable = false)
    private LocalDateTime takenAt;
}
