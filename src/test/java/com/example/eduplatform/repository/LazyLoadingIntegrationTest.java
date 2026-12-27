package com.example.eduplatform.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.example.eduplatform.domain.Course;
import com.example.eduplatform.domain.CourseModule;
import com.example.eduplatform.domain.Role;
import com.example.eduplatform.service.CourseService;
import com.example.eduplatform.support.TestData;
import org.hibernate.LazyInitializationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Демонстрация проблемы ленивой загрузки и способов её решения.
 * Тест намеренно НЕ транзакционный: после возврата из репозитория сессия закрыта (open-in-view = false).
 */
@SpringBootTest
@ActiveProfiles("test")
class LazyLoadingIntegrationTest {

    @Autowired CourseRepository courses;
    @Autowired CourseService courseService;
    @Autowired TestData data;
    @Autowired PlatformTransactionManager txManager;

    private Long courseId;

    @BeforeEach
    void createCourseWithModule() {
        courseId = new TransactionTemplate(txManager).execute(status -> {
            Course course = data.course(data.user(Role.TEACHER), data.category());
            CourseModule module = data.module(course, 1);
            data.lesson(module);
            return course.getId();
        });
    }

    @Test
    @DisplayName("PROBLEM: чтение ленивой коллекции вне транзакции -> LazyInitializationException")
    void lazyCollectionOutsideTransactionFails() {
        Course course = courses.findById(courseId).orElseThrow();

        assertThatThrownBy(() -> course.getModules().size()).isInstanceOf(LazyInitializationException.class);
    }

    @Test
    @DisplayName("PROBLEM: ленивый @ManyToOne (преподаватель) тоже недоступен вне транзакции")
    void lazyManyToOneOutsideTransactionFails() {
        Course course = courses.findById(courseId).orElseThrow();

        assertThatThrownBy(() -> course.getTeacher().getName()).isInstanceOf(LazyInitializationException.class);
    }

    @Test
    @DisplayName("FIX 1: @EntityGraph подгружает связи тем же запросом")
    void entityGraphLoadsAssociations() {
        Course course = courses.findDetailedById(courseId).orElseThrow();

        assertThat(course.getModules()).hasSize(1);
        assertThat(course.getTeacher().getName()).isNotBlank();
    }

    @Test
    @DisplayName("FIX 2: транзакция вокруг обращения к ленивым данным")
    void transactionTemplateKeepsSessionOpen() {
        int lessons = new TransactionTemplate(txManager).execute(status -> {
            Course course = courses.findById(courseId).orElseThrow();
            return course.getModules().get(0).getLessons().size();
        });

        assertThat(lessons).isEqualTo(1);
    }

    @Test
    @DisplayName("FIX 3: сервис возвращает DTO, собранный внутри транзакции")
    void serviceReturnsFullyInitializedDto() {
        var details = courseService.get(courseId);

        assertThat(details.modules()).hasSize(1);
        assertThat(details.modules().get(0).lessons()).hasSize(1);
        assertThat(details.course().teacherName()).isNotBlank();
    }
}
