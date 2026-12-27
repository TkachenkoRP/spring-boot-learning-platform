package com.example.eduplatform.config;

import com.example.eduplatform.domain.QuestionType;
import com.example.eduplatform.domain.Role;
import com.example.eduplatform.dto.AssignmentDtos;
import com.example.eduplatform.dto.CourseDtos;
import com.example.eduplatform.dto.NameDtos;
import com.example.eduplatform.dto.QuizDtos;
import com.example.eduplatform.dto.ReviewDtos;
import com.example.eduplatform.dto.UserDtos;
import com.example.eduplatform.repository.UserRepository;
import com.example.eduplatform.service.AssignmentService;
import com.example.eduplatform.service.CategoryService;
import com.example.eduplatform.service.ContentService;
import com.example.eduplatform.service.CourseService;
import com.example.eduplatform.service.EnrollmentService;
import com.example.eduplatform.service.QuizService;
import com.example.eduplatform.service.ReviewService;
import com.example.eduplatform.service.TagService;
import com.example.eduplatform.service.UserService;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * Предзаполнение БД демонстрационными данными при первом запуске
 * (включается свойством app.seed.enabled=true, по умолчанию — в профиле dev).
 * Идемпотентно: если пользователи уже есть, ничего не делает.
 */
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "app.seed.enabled", havingValue = "true")
public class DataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

    private final UserRepository userRepository;
    private final UserService users;
    private final CategoryService categories;
    private final TagService tags;
    private final CourseService courses;
    private final ContentService content;
    private final EnrollmentService enrollments;
    private final AssignmentService assignments;
    private final QuizService quizzes;
    private final ReviewService reviews;

    @Override
    public void run(String... args) {
        if (userRepository.count() > 0) {
            log.info("Database already contains data - seeding skipped");
            return;
        }
        log.info("Seeding demo data...");

        UserDtos.Response anna = user("Anna Petrova", "anna.petrova@edu.local", Role.TEACHER,
                "Senior Java developer, 10 years of teaching experience.");
        UserDtos.Response ivan = user("Ivan Sidorov", "ivan.sidorov@edu.local", Role.TEACHER,
                "Product designer and mentor.");
        UserDtos.Response oleg = user("Oleg Smirnov", "oleg.smirnov@edu.local", Role.STUDENT, "Junior developer.");
        UserDtos.Response maria = user("Maria Ivanova", "maria.ivanova@edu.local", Role.STUDENT, "Career changer.");
        UserDtos.Response dmitry = user("Dmitry Kozlov", "dmitry.kozlov@edu.local", Role.STUDENT, "Designer.");
        users.create(new UserDtos.CreateRequest("Admin", "admin@edu.local", Role.ADMIN, null));

        NameDtos.Response programming = categories.create(new NameDtos.Request("Programming"));
        NameDtos.Response design = categories.create(new NameDtos.Request("Design"));
        categories.create(new NameDtos.Request("Marketing"));

        Long java = tags.create(new NameDtos.Request("Java")).id();
        Long hibernate = tags.create(new NameDtos.Request("Hibernate")).id();
        Long beginner = tags.create(new NameDtos.Request("Beginner")).id();
        Long uiux = tags.create(new NameDtos.Request("UI/UX")).id();

        CourseDtos.Summary javaCourse = courses.create(new CourseDtos.Request(
                "Java & Hibernate Basics",
                "From Java syntax to JPA entities, relations and lazy loading.",
                40, LocalDate.now().plusDays(7), programming.id(), anna.id(), Set.of(java, hibernate, beginner)));
        CourseDtos.Summary designCourse = courses.create(new CourseDtos.Request(
                "UI/UX Design Basics",
                "Research, wireframes and prototypes in practice.",
                24, LocalDate.now().plusDays(14), design.id(), ivan.id(), Set.of(uiux, beginner)));

        CourseDtos.ModuleView intro = content.addModule(javaCourse.id(),
                new CourseDtos.ModuleRequest("Introduction to JPA", 1, "Entities, mappings and the persistence context"));
        CourseDtos.ModuleView relations = content.addModule(javaCourse.id(),
                new CourseDtos.ModuleRequest("Relations and lazy loading", 2, "1:1, 1:M, M:M and fetch strategies"));
        content.addModule(designCourse.id(), new CourseDtos.ModuleRequest("Design research", 1, "Interviews and personas"));

        CourseDtos.LessonView lesson1 = content.addLesson(intro.id(), new CourseDtos.LessonRequest(
                "What is ORM?", "Object-relational mapping lets you work with tables as objects.", "https://example.com/video/orm"));
        content.addLesson(intro.id(), new CourseDtos.LessonRequest(
                "Your first @Entity", "Annotate a class with @Entity and @Id, and Hibernate does the rest.", null));
        CourseDtos.LessonView lesson3 = content.addLesson(relations.id(), new CourseDtos.LessonRequest(
                "LazyInitializationException", "Why it happens and how to fix it: JOIN FETCH, EntityGraph, DTO.", null));

        LocalDateTime deadline = LocalDateTime.now().plusDays(30);
        AssignmentDtos.Response mapping = assignments.create(lesson1.id(), new AssignmentDtos.Request(
                "Map the Student entity", "Create an entity with id, name and e-mail.", deadline, 100));
        AssignmentDtos.Response lazy = assignments.create(lesson3.id(), new AssignmentDtos.Request(
                "Reproduce and fix LazyInitializationException", "Write a test that fails, then fix it.", deadline, 50));

        QuizDtos.View quiz = quizzes.create(intro.id(), new QuizDtos.Request(
                "JPA basics quiz", 15, 60, List.of(
                        new QuizDtos.QuestionRequest("Which annotation marks a JPA entity?", QuestionType.SINGLE_CHOICE, List.of(
                                new QuizDtos.OptionRequest("@Entity", true),
                                new QuizDtos.OptionRequest("@Component", false),
                                new QuizDtos.OptionRequest("@Service", false))),
                        new QuizDtos.QuestionRequest("Which fetch types exist in JPA?", QuestionType.MULTIPLE_CHOICE, List.of(
                                new QuizDtos.OptionRequest("LAZY", true),
                                new QuizDtos.OptionRequest("EAGER", true),
                                new QuizDtos.OptionRequest("SLOW", false))))));

        enrollments.enroll(javaCourse.id(), oleg.id());
        enrollments.enroll(javaCourse.id(), maria.id());
        enrollments.enroll(javaCourse.id(), dmitry.id());
        enrollments.enroll(designCourse.id(), dmitry.id());

        AssignmentDtos.SubmissionResponse olegWork = assignments.submit(mapping.id(),
                new AssignmentDtos.SubmitRequest(oleg.id(), "@Entity class Student { @Id Long id; String name; String email; }"));
        assignments.submit(mapping.id(), new AssignmentDtos.SubmitRequest(maria.id(), "My first entity"));
        assignments.grade(olegWork.id(), new AssignmentDtos.GradeRequest(95, "Great work!"));
        assignments.submit(lazy.id(), new AssignmentDtos.SubmitRequest(oleg.id(), "Fixed with JOIN FETCH"));

        QuizDtos.View loaded = quizzes.get(quiz.id());
        attempt(loaded, oleg.id(), true);
        attempt(loaded, maria.id(), false);

        reviews.create(javaCourse.id(), new ReviewDtos.Request(oleg.id(), 5, "Clear and practical."));
        reviews.create(javaCourse.id(), new ReviewDtos.Request(maria.id(), 4, "Good, wanted more exercises."));

        log.info("Demo data created. Teachers: ids {}, {}; students: ids {}, {}, {}",
                anna.id(), ivan.id(), oleg.id(), maria.id(), dmitry.id());
    }

    private UserDtos.Response user(String name, String email, Role role, String bio) {
        return users.create(new UserDtos.CreateRequest(name, email, role, new UserDtos.ProfileData(bio, null, null)));
    }

    /** Проходит тест: «отличник» отвечает верно на все вопросы, остальные — на половину. */
    private void attempt(QuizDtos.View quiz, Long studentId, boolean perfect) {
        QuizDtos.QuestionView first = quiz.questions().get(0);
        QuizDtos.QuestionView second = quiz.questions().get(1);
        Set<Long> firstAnswer = Set.of(first.options().get(0).id());
        Set<Long> secondAnswer = perfect
                ? Set.of(second.options().get(0).id(), second.options().get(1).id())
                : Set.of(second.options().get(2).id());
        quizzes.attempt(quiz.id(), new QuizDtos.AttemptRequest(studentId,
                Map.of(first.id(), firstAnswer, second.id(), secondAnswer)));
    }
}
