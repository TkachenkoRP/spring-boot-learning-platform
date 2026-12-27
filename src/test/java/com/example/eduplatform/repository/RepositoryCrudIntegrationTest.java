package com.example.eduplatform.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.example.eduplatform.domain.Assignment;
import com.example.eduplatform.domain.Category;
import com.example.eduplatform.domain.Course;
import com.example.eduplatform.domain.CourseModule;
import com.example.eduplatform.domain.Enrollment;
import com.example.eduplatform.domain.Lesson;
import com.example.eduplatform.domain.Role;
import com.example.eduplatform.domain.Submission;
import com.example.eduplatform.domain.Tag;
import com.example.eduplatform.domain.User;
import com.example.eduplatform.support.TestData;
import jakarta.persistence.EntityManager;
import java.time.LocalDateTime;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

/** CRUD на уровне репозиториев: создание схемы, каскады, ограничения уникальности, M:M. */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class RepositoryCrudIntegrationTest {

    @Autowired UserRepository users;
    @Autowired ProfileRepository profiles;
    @Autowired CategoryRepository categories;
    @Autowired TagRepository tags;
    @Autowired CourseRepository courses;
    @Autowired LessonRepository lessons;
    @Autowired AssignmentRepository assignments;
    @Autowired SubmissionRepository submissions;
    @Autowired EnrollmentRepository enrollments;
    @Autowired TestData data;
    @Autowired EntityManager em;

    private void flushAndClear() {
        em.flush();
        em.clear();
    }

    @Test
    @DisplayName("Create + read: пользователь сохраняется вместе с профилем (каскад 1:1)")
    void createUserWithProfile() {
        User saved = data.userWithProfile(Role.STUDENT, "Hello, I am a student");
        flushAndClear();

        User found = users.findById(saved.getId()).orElseThrow();
        assertThat(found.getProfile()).isNotNull();
        assertThat(found.getProfile().getBio()).isEqualTo("Hello, I am a student");
        assertThat(found.getProfile().getUser().getId()).isEqualTo(found.getId());
    }

    @Test
    @DisplayName("Update: изменение управляемой сущности сохраняется при flush")
    void updateUser() {
        User saved = data.user(Role.STUDENT);
        saved.setName("Renamed");
        flushAndClear();

        assertThat(users.findById(saved.getId()).orElseThrow().getName()).isEqualTo("Renamed");
    }

    @Test
    @DisplayName("Delete: удаление пользователя каскадно удаляет профиль")
    void deleteUserCascadesToProfile() {
        User saved = data.userWithProfile(Role.STUDENT, "bio");
        flushAndClear();
        Long profileId = profiles.findByUserId(saved.getId()).orElseThrow().getId();

        users.deleteById(saved.getId());
        flushAndClear();

        assertThat(users.findById(saved.getId())).isEmpty();
        assertThat(profiles.findById(profileId)).isEmpty();
    }

    @Test
    @DisplayName("E-mail пользователя уникален на уровне БД")
    void duplicateEmailViolatesUniqueConstraint() {
        User first = data.user(Role.STUDENT);
        User second = new User();
        second.setName("Clone");
        second.setEmail(first.getEmail());
        second.setRole(Role.STUDENT);

        assertThatThrownBy(() -> users.saveAndFlush(second)).isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    @DisplayName("Каскадное сохранение курса вместе с модулями и уроками")
    void courseCascadesToModulesAndLessons() {
        User teacher = data.user(Role.TEACHER);
        Category category = data.category();
        Course course = new Course();
        course.setTitle("Cascade course");
        course.setTeacher(teacher);
        course.setCategory(category);
        CourseModule module = new CourseModule();
        module.setTitle("M1");
        module.setOrderIndex(1);
        Lesson lesson = new Lesson();
        lesson.setTitle("L1");
        module.addLesson(lesson);
        course.addModule(module);

        courses.save(course);
        flushAndClear();

        Course found = courses.findDetailedById(course.getId()).orElseThrow();
        assertThat(found.getModules()).hasSize(1);
        assertThat(found.getModules().get(0).getLessons()).extracting(Lesson::getTitle).containsExactly("L1");
        assertThat(found.getTeacher().getId()).isEqualTo(teacher.getId());
    }

    @Test
    @DisplayName("Удаление курса каскадно удаляет модули, уроки и задания")
    void deleteCourseCascadesDownTheTree() {
        Course course = data.course(data.user(Role.TEACHER), data.category());
        CourseModule module = data.module(course, 1);
        Lesson lesson = data.lesson(module);
        Assignment assignment = data.assignment(lesson, null, 100);
        flushAndClear();

        courses.deleteById(course.getId());
        flushAndClear();

        assertThat(courses.findById(course.getId())).isEmpty();
        assertThat(lessons.findById(lesson.getId())).isEmpty();
        assertThat(assignments.findById(assignment.getId())).isEmpty();
    }

    @Test
    @DisplayName("M:M курс-тег через таблицу course_tag")
    void courseTagManyToMany() {
        Course course = data.course(data.user(Role.TEACHER), data.category());
        Tag tag = new Tag();
        tag.setName(TestData.unique("tag"));
        tags.save(tag);
        course.getTags().add(tag);
        flushAndClear();

        assertThat(courses.findByTagsIdOrderByIdAsc(tag.getId())).extracting(Course::getId).containsExactly(course.getId());
        Tag reloaded = tags.findById(tag.getId()).orElseThrow();
        assertThat(reloaded.getCourses()).hasSize(1);
    }

    @Test
    @DisplayName("Студент не может сдать два решения на одно задание (ограничение БД)")
    void submissionIsUniquePerStudentAndAssignment() {
        Course course = data.course(data.user(Role.TEACHER), data.category());
        Assignment assignment = data.assignment(data.lesson(data.module(course, 1)), null, 10);
        User student = data.user(Role.STUDENT);

        submissions.saveAndFlush(submission(assignment, student));

        assertThatThrownBy(() -> submissions.saveAndFlush(submission(assignment, student)))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    @DisplayName("Запись студента на курс уникальна (ограничение БД)")
    void enrollmentIsUniquePerUserAndCourse() {
        Course course = data.course(data.user(Role.TEACHER), data.category());
        User student = data.user(Role.STUDENT);
        data.enroll(student, course);
        em.flush();

        Enrollment duplicate = new Enrollment();
        duplicate.setUser(student);
        duplicate.setCourse(course);
        duplicate.setEnrollDate(java.time.LocalDate.now());

        assertThatThrownBy(() -> enrollments.saveAndFlush(duplicate)).isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    @DisplayName("Категории: поиск по имени без учёта регистра")
    void categoryLookupIgnoreCase() {
        Category category = data.category();

        assertThat(categories.existsByNameIgnoreCase(category.getName().toUpperCase())).isTrue();
        assertThat(categories.existsByNameIgnoreCase("no-such-category")).isFalse();
    }

    private Submission submission(Assignment assignment, User student) {
        Submission submission = new Submission();
        submission.setAssignment(assignment);
        submission.setStudent(student);
        submission.setContent("answer");
        submission.setSubmittedAt(LocalDateTime.now());
        return submission;
    }
}
