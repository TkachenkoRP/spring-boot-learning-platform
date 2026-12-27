package com.example.eduplatform.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.example.eduplatform.domain.Assignment;
import com.example.eduplatform.domain.Course;
import com.example.eduplatform.domain.Lesson;
import com.example.eduplatform.domain.Role;
import com.example.eduplatform.domain.User;
import com.example.eduplatform.dto.AssignmentDtos;
import com.example.eduplatform.dto.NotificationDto;
import com.example.eduplatform.exception.BusinessRuleException;
import com.example.eduplatform.exception.DuplicateResourceException;
import com.example.eduplatform.support.TestData;
import java.time.LocalDateTime;
import java.util.List;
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
class AssignmentServiceIntegrationTest {

    @Autowired AssignmentService service;
    @Autowired NotificationService notifications;
    @Autowired TestData data;

    private User teacher;
    private User student;
    private Course course;
    private Lesson lesson;
    private Assignment assignment;

    @BeforeEach
    void setUp() {
        teacher = data.user(Role.TEACHER);
        student = data.user(Role.STUDENT);
        course = data.course(teacher, data.category());
        lesson = data.lesson(data.module(course, 1));
        assignment = data.assignment(lesson, LocalDateTime.now().plusDays(7), 100);
        data.enroll(student, course);
    }

    @Test
    @DisplayName("Преподаватель создаёт задание — записанные студенты получают уведомление")
    void createAssignmentNotifiesStudents() {
        AssignmentDtos.Response created = service.create(lesson.getId(),
                new AssignmentDtos.Request("New HW", "Description", LocalDateTime.now().plusDays(3), 50));

        assertThat(created.id()).isNotNull();
        assertThat(created.maxScore()).isEqualTo(50);
        assertThat(notifications.forUser(student.getId())).extracting(NotificationDto::message)
                .anyMatch(m -> m.contains("New HW"));
    }

    @Test
    @DisplayName("Студент сдаёт решение")
    void submitSuccess() {
        AssignmentDtos.SubmissionResponse response = service.submit(assignment.getId(),
                new AssignmentDtos.SubmitRequest(student.getId(), "my answer"));

        assertThat(response.studentId()).isEqualTo(student.getId());
        assertThat(response.score()).isNull();
        assertThat(service.submissionsFor(assignment.getId())).hasSize(1);
    }

    @Test
    @DisplayName("Повторная сдача того же задания запрещена (409)")
    void submitTwiceFails() {
        service.submit(assignment.getId(), new AssignmentDtos.SubmitRequest(student.getId(), "first"));

        assertThatThrownBy(() -> service.submit(assignment.getId(),
                new AssignmentDtos.SubmitRequest(student.getId(), "second")))
                .isInstanceOf(DuplicateResourceException.class);
    }

    @Test
    @DisplayName("Студент, не записанный на курс, не может сдать решение")
    void submitWithoutEnrollmentFails() {
        User outsider = data.user(Role.STUDENT);

        assertThatThrownBy(() -> service.submit(assignment.getId(),
                new AssignmentDtos.SubmitRequest(outsider.getId(), "answer")))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("not enrolled");
    }

    @Test
    @DisplayName("После дедлайна сдача невозможна")
    void submitAfterDeadlineFails() {
        Assignment expired = data.assignment(lesson, LocalDateTime.now().minusDays(1), 10);

        assertThatThrownBy(() -> service.submit(expired.getId(),
                new AssignmentDtos.SubmitRequest(student.getId(), "late")))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("deadline");
    }

    @Test
    @DisplayName("Преподаватель оценивает работу, студент получает уведомление")
    void gradeSuccess() {
        var submission = service.submit(assignment.getId(),
                new AssignmentDtos.SubmitRequest(student.getId(), "answer"));

        var graded = service.grade(submission.id(), new AssignmentDtos.GradeRequest(88, "Nice"));

        assertThat(graded.score()).isEqualTo(88);
        assertThat(graded.feedback()).isEqualTo("Nice");
        assertThat(notifications.forUser(student.getId())).extracting(NotificationDto::message)
                .anyMatch(m -> m.contains("88/100"));
    }

    @Test
    @DisplayName("Оценка выше максимального балла отклоняется")
    void gradeAboveMaxFails() {
        var submission = service.submit(assignment.getId(),
                new AssignmentDtos.SubmitRequest(student.getId(), "answer"));

        assertThatThrownBy(() -> service.grade(submission.id(), new AssignmentDtos.GradeRequest(101, null)))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    @DisplayName("Список заданий студента показывает статус сдачи и оценку")
    void studentAssignmentsView() {
        var submission = service.submit(assignment.getId(),
                new AssignmentDtos.SubmitRequest(student.getId(), "answer"));
        service.grade(submission.id(), new AssignmentDtos.GradeRequest(70, "ok"));
        Assignment second = data.assignment(lesson, LocalDateTime.now().plusDays(2), 10);

        List<AssignmentDtos.StudentAssignmentView> views = service.forStudent(student.getId());

        assertThat(views).hasSize(2);
        assertThat(views).filteredOn(v -> v.assignmentId().equals(assignment.getId()))
                .singleElement()
                .satisfies(v -> {
                    assertThat(v.submitted()).isTrue();
                    assertThat(v.score()).isEqualTo(70);
                });
        assertThat(views).filteredOn(v -> v.assignmentId().equals(second.getId()))
                .singleElement()
                .satisfies(v -> assertThat(v.submitted()).isFalse());
    }
}
