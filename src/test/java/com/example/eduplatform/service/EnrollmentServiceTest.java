package com.example.eduplatform.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.example.eduplatform.domain.Course;
import com.example.eduplatform.domain.Enrollment;
import com.example.eduplatform.domain.Role;
import com.example.eduplatform.domain.User;
import com.example.eduplatform.dto.EnrollmentDtos;
import com.example.eduplatform.exception.BusinessRuleException;
import com.example.eduplatform.exception.DuplicateResourceException;
import com.example.eduplatform.repository.EnrollmentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

/** Модульный тест бизнес-логики записи на курс: репозиторий и поиск сущностей замоканы. */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class EnrollmentServiceTest {

    @Mock EnrollmentRepository enrollments;
    @Mock EntityLookup lookup;
    @Mock NotificationService notifications;
    @InjectMocks EnrollmentService service;

    private User teacher;
    private User student;
    private Course course;

    @BeforeEach
    void setUp() {
        teacher = user(1L, Role.TEACHER);
        student = user(2L, Role.STUDENT);
        course = new Course();
        course.setId(10L);
        course.setTitle("Java");
        course.setTeacher(teacher);
        when(lookup.course(10L)).thenReturn(course);
        when(lookup.student(2L)).thenReturn(student);
    }

    private static User user(Long id, Role role) {
        User user = new User();
        user.setId(id);
        user.setName("user" + id);
        user.setRole(role);
        return user;
    }

    @Test
    @DisplayName("Успешная запись сохраняет Enrollment и уведомляет преподавателя")
    void enrollSavesAndNotifies() {
        when(enrollments.existsByUserIdAndCourseId(2L, 10L)).thenReturn(false);

        EnrollmentDtos.Response response = service.enroll(10L, 2L);

        assertThat(response.courseId()).isEqualTo(10L);
        assertThat(response.userId()).isEqualTo(2L);
        verify(enrollments).save(any(Enrollment.class));
        verify(notifications).notify(any(User.class), anyString());
    }

    @Test
    @DisplayName("Дубликат записи не сохраняется")
    void duplicateIsNotSaved() {
        when(enrollments.existsByUserIdAndCourseId(2L, 10L)).thenReturn(true);

        assertThatThrownBy(() -> service.enroll(10L, 2L)).isInstanceOf(DuplicateResourceException.class);
        verify(enrollments, never()).save(any());
    }

    @Test
    @DisplayName("Не-студент отклоняется на этапе проверки роли")
    void nonStudentRejected() {
        when(lookup.student(1L)).thenThrow(new BusinessRuleException("User 1 is not a student"));

        assertThatThrownBy(() -> service.enroll(10L, 1L)).isInstanceOf(BusinessRuleException.class);
        verify(enrollments, never()).save(any());
    }
}
