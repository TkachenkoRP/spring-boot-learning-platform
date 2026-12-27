package com.example.eduplatform.support;

import com.example.eduplatform.domain.Assignment;
import com.example.eduplatform.domain.Category;
import com.example.eduplatform.domain.Course;
import com.example.eduplatform.domain.CourseModule;
import com.example.eduplatform.domain.Enrollment;
import com.example.eduplatform.domain.EnrollmentStatus;
import com.example.eduplatform.domain.Lesson;
import com.example.eduplatform.domain.Profile;
import com.example.eduplatform.domain.QuestionType;
import com.example.eduplatform.domain.Role;
import com.example.eduplatform.domain.User;
import com.example.eduplatform.dto.QuizDtos;
import com.example.eduplatform.repository.AssignmentRepository;
import com.example.eduplatform.repository.CategoryRepository;
import com.example.eduplatform.repository.CourseModuleRepository;
import com.example.eduplatform.repository.CourseRepository;
import com.example.eduplatform.repository.EnrollmentRepository;
import com.example.eduplatform.repository.LessonRepository;
import com.example.eduplatform.repository.UserRepository;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** Фабрика тестовых данных: каждый вызов создаёт объекты с уникальными значениями. */
@Component
@RequiredArgsConstructor
public class TestData {

    private final UserRepository users;
    private final CategoryRepository categories;
    private final CourseRepository courses;
    private final CourseModuleRepository modules;
    private final LessonRepository lessons;
    private final AssignmentRepository assignments;
    private final EnrollmentRepository enrollments;

    public static String unique(String prefix) {
        return prefix + "-" + UUID.randomUUID().toString().substring(0, 8);
    }

    public User user(Role role) {
        User user = new User();
        user.setName(unique(role.name().toLowerCase()));
        user.setEmail(unique("user") + "@test.dev");
        user.setRole(role);
        return users.save(user);
    }

    public User userWithProfile(Role role, String bio) {
        User user = new User();
        user.setName(unique("profiled"));
        user.setEmail(unique("profiled") + "@test.dev");
        user.setRole(role);
        Profile profile = new Profile();
        profile.setBio(bio);
        user.setProfile(profile);
        return users.save(user);
    }

    public Category category() {
        Category category = new Category();
        category.setName(unique("category"));
        return categories.save(category);
    }

    public Course course(User teacher, Category category) {
        Course course = new Course();
        course.setTitle(unique("course"));
        course.setDescription("Test course");
        course.setDuration(10);
        course.setStartDate(LocalDate.now());
        course.setTeacher(teacher);
        course.setCategory(category);
        return courses.save(course);
    }

    public CourseModule module(Course course, int orderIndex) {
        CourseModule module = new CourseModule();
        module.setTitle(unique("module"));
        module.setOrderIndex(orderIndex);
        course.addModule(module);
        return modules.save(module);
    }

    public Lesson lesson(CourseModule module) {
        Lesson lesson = new Lesson();
        lesson.setTitle(unique("lesson"));
        lesson.setContent("Lesson content");
        module.addLesson(lesson);
        return lessons.save(lesson);
    }

    public Assignment assignment(Lesson lesson, LocalDateTime dueDate, int maxScore) {
        Assignment assignment = new Assignment();
        assignment.setTitle(unique("assignment"));
        assignment.setDescription("Do the work");
        assignment.setDueDate(dueDate);
        assignment.setMaxScore(maxScore);
        assignment.setLesson(lesson);
        lesson.getAssignments().add(assignment);
        return assignments.save(assignment);
    }

    public Enrollment enroll(User student, Course course) {
        Enrollment enrollment = new Enrollment();
        enrollment.setUser(student);
        enrollment.setCourse(course);
        enrollment.setEnrollDate(LocalDate.now());
        enrollment.setStatus(EnrollmentStatus.ACTIVE);
        return enrollments.save(enrollment);
    }

    /** Тест из двух вопросов; правильные варианты всегда идут первыми. */
    public static QuizDtos.Request quizRequest() {
        return new QuizDtos.Request("Quiz " + unique("q"), 10, 60, List.of(
                new QuizDtos.QuestionRequest("Single?", QuestionType.SINGLE_CHOICE, List.of(
                        new QuizDtos.OptionRequest("A (correct)", true),
                        new QuizDtos.OptionRequest("B", false))),
                new QuizDtos.QuestionRequest("Multiple?", QuestionType.MULTIPLE_CHOICE, List.of(
                        new QuizDtos.OptionRequest("X (correct)", true),
                        new QuizDtos.OptionRequest("Y (correct)", true),
                        new QuizDtos.OptionRequest("Z", false)))));
    }
}
