package com.example.eduplatform.config;

import static org.assertj.core.api.Assertions.assertThat;

import com.example.eduplatform.domain.Role;
import com.example.eduplatform.repository.CourseRepository;
import com.example.eduplatform.repository.UserRepository;
import com.example.eduplatform.service.AnalyticsService;
import com.example.eduplatform.service.CourseService;
import com.example.eduplatform.service.UserService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

/** Проверяет, что демо-данные создаются «из коробки» и сценарий сидера проходит все бизнес-правила. */
@SpringBootTest(properties = {
        "app.seed.enabled=true",
        "spring.datasource.url=jdbc:h2:mem:seeded;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1"
})
@ActiveProfiles("test")
class DataSeederIntegrationTest {

    @Autowired UserRepository users;
    @Autowired CourseRepository courses;
    @Autowired UserService userService;
    @Autowired CourseService courseService;
    @Autowired AnalyticsService analytics;

    @Test
    @DisplayName("Сидер создаёт пользователей всех ролей и курсы")
    void seedsUsersAndCourses() {
        assertThat(users.count()).isEqualTo(6);
        assertThat(userService.list(Role.TEACHER)).hasSize(2);
        assertThat(userService.list(Role.STUDENT)).hasSize(3);
        assertThat(courses.count()).isEqualTo(2);
    }

    @Test
    @DisplayName("Демо-курс содержит модули, уроки и тест")
    void seededCourseHasStructure() {
        var javaCourse = courseService.list(null, null, null).get(0);
        var details = courseService.get(javaCourse.id());

        assertThat(details.modules()).hasSize(2);
        assertThat(details.modules().get(0).lessons()).hasSize(2);
        assertThat(details.modules().get(0).quizId()).isNotNull();
        assertThat(details.course().tags()).contains("Java", "Hibernate");
    }

    @Test
    @DisplayName("Рейтинг: у лучшего студента средний балл выше")
    void leaderboardIsOrdered() {
        var board = analytics.leaderboard(10);

        assertThat(board).hasSize(2);
        assertThat(board.get(0).averageQuizScore()).isGreaterThan(board.get(1).averageQuizScore());
        assertThat(board.get(0).rank()).isEqualTo(1);
    }
}
