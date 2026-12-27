package com.example.eduplatform.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.example.eduplatform.domain.Course;
import com.example.eduplatform.domain.EnrollmentStatus;
import com.example.eduplatform.domain.Role;
import com.example.eduplatform.domain.User;
import com.example.eduplatform.dto.EnrollmentDtos;
import com.example.eduplatform.exception.BusinessRuleException;
import com.example.eduplatform.exception.DuplicateResourceException;
import com.example.eduplatform.exception.ResourceNotFoundException;
import com.example.eduplatform.support.TestData;
import jakarta.persistence.EntityManager;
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
class EnrollmentServiceIntegrationTest {

    @Autowired EnrollmentService service;
    @Autowired NotificationService notifications;
    @Autowired TestData data;
    @Autowired EntityManager em;

    private User teacher;
    private User student;
    private Course course;

    @BeforeEach
    void setUp() {
        teacher = data.user(Role.TEACHER);
        student = data.user(Role.STUDENT);
        course = data.course(teacher, data.category());
    }

    @Test
    @DisplayName("Студент записывается на курс, преподаватель получает уведомление")
    void enrollSuccess() {
        EnrollmentDtos.Response response = service.enroll(course.getId(), student.getId());

        assertThat(response.status()).isEqualTo(EnrollmentStatus.ACTIVE);
        assertThat(response.userId()).isEqualTo(student.getId());
        assertThat(notifications.forUser(teacher.getId())).hasSize(1);
    }

    @Test
    @DisplayName("Повторная запись на тот же курс отклоняется (409)")
    void enrollTwiceFails() {
        service.enroll(course.getId(), student.getId());

        assertThatThrownBy(() -> service.enroll(course.getId(), student.getId()))
                .isInstanceOf(DuplicateResourceException.class);
    }

    @Test
    @DisplayName("Преподаватель не может записаться как студент")
    void teacherCannotEnroll() {
        assertThatThrownBy(() -> service.enroll(course.getId(), teacher.getId()))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    @DisplayName("Запись на несуществующий курс -> 404")
    void enrollUnknownCourse() {
        assertThatThrownBy(() -> service.enroll(999_999L, student.getId()))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    @DisplayName("Списки: курсы студента и студенты курса")
    void listsReflectEnrollments() {
        User second = data.user(Role.STUDENT);
        service.enroll(course.getId(), student.getId());
        service.enroll(course.getId(), second.getId());
        em.flush();
        em.clear();

        assertThat(service.forCourse(course.getId())).extracting(EnrollmentDtos.Response::userId)
                .containsExactlyInAnyOrder(student.getId(), second.getId());
        assertThat(service.forUser(student.getId())).extracting(EnrollmentDtos.Response::courseId)
                .containsExactly(course.getId());
    }

    @Test
    @DisplayName("Отписка удаляет запись; повторная отписка -> 404")
    void unenroll() {
        service.enroll(course.getId(), student.getId());
        em.flush();

        service.unenroll(course.getId(), student.getId());
        em.flush();
        em.clear();

        assertThat(service.forCourse(course.getId())).isEmpty();
        assertThatThrownBy(() -> service.unenroll(course.getId(), student.getId()))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    @DisplayName("Завершение курса меняет статус записи на COMPLETED")
    void complete() {
        service.enroll(course.getId(), student.getId());

        EnrollmentDtos.Response completed = service.complete(course.getId(), student.getId());

        assertThat(completed.status()).isEqualTo(EnrollmentStatus.COMPLETED);
    }
}
