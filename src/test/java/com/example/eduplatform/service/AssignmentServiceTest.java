package com.example.eduplatform.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.example.eduplatform.domain.Assignment;
import com.example.eduplatform.domain.Submission;
import com.example.eduplatform.domain.User;
import com.example.eduplatform.dto.AssignmentDtos;
import com.example.eduplatform.exception.BusinessRuleException;
import com.example.eduplatform.exception.ResourceNotFoundException;
import com.example.eduplatform.repository.AssignmentRepository;
import com.example.eduplatform.repository.EnrollmentRepository;
import com.example.eduplatform.repository.SubmissionRepository;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class AssignmentServiceTest {

    @Mock AssignmentRepository assignments;
    @Mock SubmissionRepository submissions;
    @Mock EnrollmentRepository enrollments;
    @Mock EntityLookup lookup;
    @Mock NotificationService notifications;

    private AssignmentService service;
    private Submission submission;

    @BeforeEach
    void setUp() {
        service = new AssignmentService(assignments, submissions, enrollments, lookup, notifications);
        Assignment assignment = new Assignment();
        assignment.setId(5L);
        assignment.setTitle("HW");
        assignment.setMaxScore(10);
        User student = new User();
        student.setId(2L);
        student.setName("Student");
        submission = new Submission();
        submission.setId(7L);
        submission.setAssignment(assignment);
        submission.setStudent(student);
        when(submissions.findById(7L)).thenReturn(Optional.of(submission));
    }

    @Test
    @DisplayName("Оценка в пределах максимума сохраняется и уведомляет студента")
    void gradeWithinLimit() {
        AssignmentDtos.SubmissionResponse response =
                service.grade(7L, new AssignmentDtos.GradeRequest(10, "perfect"));

        assertThat(response.score()).isEqualTo(10);
        assertThat(submission.getFeedback()).isEqualTo("perfect");
        verify(notifications).notify(submission.getStudent(), "Your work \"HW\" was graded: 10/10");
    }

    @Test
    @DisplayName("Оценка выше максимума отклоняется без уведомлений")
    void gradeAboveLimit() {
        assertThatThrownBy(() -> service.grade(7L, new AssignmentDtos.GradeRequest(11, null)))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("exceeds");
        verify(notifications, never()).notify(any(User.class), anyString());
        assertThat(submission.getScore()).isNull();
    }

    @Test
    @DisplayName("Оценка несуществующей работы -> ResourceNotFoundException")
    void gradeUnknownSubmission() {
        assertThatThrownBy(() -> service.grade(404L, new AssignmentDtos.GradeRequest(1, null)))
                .isInstanceOf(ResourceNotFoundException.class);
    }
}
