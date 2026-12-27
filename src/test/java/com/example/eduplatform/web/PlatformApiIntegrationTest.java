package com.example.eduplatform.web;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.eduplatform.domain.Category;
import com.example.eduplatform.domain.Role;
import com.example.eduplatform.domain.User;
import com.example.eduplatform.support.TestData;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

/**
 * Сквозные тесты REST API (без транзакции теста: каждый запрос — отдельная транзакция, как в продакшене).
 * Данные уникальны за счёт случайных суффиксов, поэтому тесты не мешают друг другу.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class PlatformApiIntegrationTest {

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired TestData data;

    private ResultActions postJson(String url, Object body) throws Exception {
        return mvc.perform(post(url).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body)));
    }

    private ResultActions putJson(String url, Object body) throws Exception {
        return mvc.perform(put(url).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body)));
    }

    private long idOf(ResultActions result) throws Exception {
        return json.readTree(result.andReturn().getResponse().getContentAsString()).get("id").asLong();
    }

    @Test
    @DisplayName("POST /api/users -> 201, повтор e-mail -> 409")
    void createUserAndDuplicateEmail() throws Exception {
        String email = TestData.unique("api") + "@test.dev";
        Map<String, Object> body = Map.of("name", "API User", "email", email, "role", "STUDENT");

        postJson("/api/users", body).andExpect(status().isCreated()).andExpect(jsonPath("$.email", is(email)));
        postJson("/api/users", body).andExpect(status().isConflict()).andExpect(jsonPath("$.status", is(409)));
    }

    @Test
    @DisplayName("Невалидный запрос -> 400 с описанием полей")
    void validationErrors() throws Exception {
        postJson("/api/users", Map.of("name", "", "email", "not-an-email", "role", "STUDENT"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.name").exists())
                .andExpect(jsonPath("$.fieldErrors.email").exists());
    }

    @Test
    @DisplayName("Некорректный JSON и неизвестная роль -> 400")
    void malformedJson() throws Exception {
        mvc.perform(post("/api/users").contentType(MediaType.APPLICATION_JSON).content("{ broken"))
                .andExpect(status().isBadRequest());
        postJson("/api/users", Map.of("name", "X", "email", "x@test.dev", "role", "WIZARD"))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("Несуществующий ресурс -> 404 в едином формате ошибки")
    void notFound() throws Exception {
        mvc.perform(get("/api/courses/999999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message", is("Course with id 999999 not found")))
                .andExpect(jsonPath("$.path", is("/api/courses/999999")));
        mvc.perform(get("/api/users/abc")).andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("Создание курса с категорией, преподавателем, модулем и уроком; чтение структуры")
    void courseWithContentStructure() throws Exception {
        User teacher = data.user(Role.TEACHER);
        Category category = data.category();

        long courseId = idOf(postJson("/api/courses", Map.of(
                "title", "REST course", "description", "d", "duration", 12,
                "categoryId", category.getId(), "teacherId", teacher.getId()))
                .andExpect(status().isCreated()));
        long moduleId = idOf(postJson("/api/courses/" + courseId + "/modules",
                Map.of("title", "Module 1", "orderIndex", 1)).andExpect(status().isCreated()));
        postJson("/api/courses/" + courseId + "/modules", Map.of("title", "Dup", "orderIndex", 1))
                .andExpect(status().isConflict());
        postJson("/api/modules/" + moduleId + "/lessons",
                Map.of("title", "Lesson 1", "content", "Hello")).andExpect(status().isCreated());

        mvc.perform(get("/api/courses/" + courseId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.course.title", is("REST course")))
                .andExpect(jsonPath("$.course.teacherId", is((int) (long) teacher.getId())))
                .andExpect(jsonPath("$.modules", hasSize(1)))
                .andExpect(jsonPath("$.modules[0].lessons[0].title", is("Lesson 1")));

        putJson("/api/courses/" + courseId, Map.of(
                "title", "Renamed", "categoryId", category.getId(), "teacherId", teacher.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title", is("Renamed")));

        mvc.perform(delete("/api/courses/" + courseId)).andExpect(status().isNoContent());
        mvc.perform(get("/api/courses/" + courseId)).andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("Курс нельзя создать с преподавателем-студентом (422)")
    void courseWithStudentAsTeacher() throws Exception {
        User student = data.user(Role.STUDENT);
        Category category = data.category();

        postJson("/api/courses", Map.of("title", "Bad", "categoryId", category.getId(), "teacherId", student.getId()))
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    @DisplayName("Полный сценарий: запись -> сдача задания -> оценка -> тест -> отзыв -> прогресс")
    void fullLearningFlow() throws Exception {
        User teacher = data.user(Role.TEACHER);
        User student = data.user(Role.STUDENT);
        var course = data.course(teacher, data.category());
        var module = data.module(course, 1);
        var lesson = data.lesson(module);

        long assignmentId = idOf(postJson("/api/lessons/" + lesson.getId() + "/assignments", Map.of(
                "title", "HW", "maxScore", 100, "dueDate", LocalDateTime.now().plusDays(5).toString()))
                .andExpect(status().isCreated()));

        // не записан -> нельзя сдать
        postJson("/api/assignments/" + assignmentId + "/submit",
                Map.of("studentId", student.getId(), "content", "answer")).andExpect(status().isUnprocessableEntity());

        // запись: 201, повтор: 409
        mvc.perform(post("/api/courses/" + course.getId() + "/enroll").param("user", student.getId().toString()))
                .andExpect(status().isCreated());
        mvc.perform(post("/api/courses/" + course.getId() + "/enroll").param("user", student.getId().toString()))
                .andExpect(status().isConflict());
        mvc.perform(get("/api/courses/" + course.getId() + "/students"))
                .andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(1)));

        // сдача: 201, повтор: 409
        long submissionId = idOf(postJson("/api/assignments/" + assignmentId + "/submit",
                Map.of("studentId", student.getId(), "content", "answer")).andExpect(status().isCreated()));
        postJson("/api/assignments/" + assignmentId + "/submit",
                Map.of("studentId", student.getId(), "content", "again")).andExpect(status().isConflict());

        // оценка
        putJson("/api/submissions/" + submissionId + "/grade", Map.of("score", 90, "feedback", "good"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.score", is(90)));
        putJson("/api/submissions/" + submissionId + "/grade", Map.of("score", 500))
                .andExpect(status().isUnprocessableEntity());

        mvc.perform(get("/api/users/" + student.getId() + "/assignments"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].submitted", is(true)))
                .andExpect(jsonPath("$[0].score", is(90)));

        // тест
        var quizBody = TestData.quizRequest();
        long quizId = idOf(postJson("/api/modules/" + module.getId() + "/quiz", quizBody).andExpect(status().isCreated()));
        var quiz = json.readTree(mvc.perform(get("/api/quizzes/" + quizId)).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString());
        long q1 = quiz.get("questions").get(0).get("id").asLong();
        long q1Correct = quiz.get("questions").get(0).get("options").get(0).get("id").asLong();
        long q2 = quiz.get("questions").get(1).get("id").asLong();
        long q2a = quiz.get("questions").get(1).get("options").get(0).get("id").asLong();
        long q2b = quiz.get("questions").get(1).get("options").get(1).get("id").asLong();

        postJson("/api/quizzes/" + quizId + "/attempts", Map.of("studentId", student.getId(),
                "answers", Map.of(String.valueOf(q1), List.of(q1Correct), String.valueOf(q2), List.of(q2a, q2b))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.score", is(100)))
                .andExpect(jsonPath("$.passed", is(true)));
        mvc.perform(get("/api/quizzes/" + quizId + "/stats"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.attempts", is(1)));

        // отзыв
        postJson("/api/courses/" + course.getId() + "/reviews",
                Map.of("studentId", student.getId(), "rating", 5, "comment", "Great"))
                .andExpect(status().isCreated());
        postJson("/api/courses/" + course.getId() + "/reviews", Map.of("studentId", student.getId(), "rating", 9))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/api/courses/" + course.getId() + "/reviews"))
                .andExpect(jsonPath("$.averageRating", is(5.0))).andExpect(jsonPath("$.count", is(1)));

        // прогресс и уведомления
        mvc.perform(get("/api/users/" + student.getId() + "/progress"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.submittedAssignments", is(1)))
                .andExpect(jsonPath("$.averageAssignmentPercent", is(90.0)))
                .andExpect(jsonPath("$.averageQuizScore", is(100.0)));
        mvc.perform(get("/api/users/" + student.getId() + "/notifications"))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].read", is(false)));

        // отписка
        mvc.perform(delete("/api/courses/" + course.getId() + "/enroll").param("user", student.getId().toString()))
                .andExpect(status().isNoContent());
    }

    @Test
    @DisplayName("Теги и категории: CRUD и ограничения удаления")
    void categoriesAndTags() throws Exception {
        String name = TestData.unique("Cat");
        long categoryId = idOf(postJson("/api/categories", Map.of("name", name)).andExpect(status().isCreated()));
        postJson("/api/categories", Map.of("name", name.toUpperCase())).andExpect(status().isConflict());
        putJson("/api/categories/" + categoryId, Map.of("name", name + "-2"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.name", is(name + "-2")));

        long tagId = idOf(postJson("/api/tags", Map.of("name", TestData.unique("Tag"))).andExpect(status().isCreated()));
        User teacher = data.user(Role.TEACHER);
        long courseId = idOf(postJson("/api/courses", Map.of("title", "Tagged", "categoryId", categoryId,
                "teacherId", teacher.getId(), "tagIds", List.of(tagId))).andExpect(status().isCreated()));

        // категория с курсами не удаляется
        mvc.perform(delete("/api/categories/" + categoryId)).andExpect(status().isUnprocessableEntity());
        mvc.perform(get("/api/courses").param("tagId", String.valueOf(tagId)))
                .andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id", is((int) courseId)));

        // тег удаляется вместе со связями курса
        mvc.perform(delete("/api/tags/" + tagId)).andExpect(status().isNoContent());
        mvc.perform(get("/api/courses/" + courseId))
                .andExpect(status().isOk()).andExpect(jsonPath("$.course.tags", hasSize(0)));

        mvc.perform(delete("/api/courses/" + courseId)).andExpect(status().isNoContent());
        mvc.perform(delete("/api/categories/" + categoryId)).andExpect(status().isNoContent());
    }
}
