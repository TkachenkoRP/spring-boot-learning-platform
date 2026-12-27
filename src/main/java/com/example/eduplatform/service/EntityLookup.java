package com.example.eduplatform.service;

import com.example.eduplatform.domain.Assignment;
import com.example.eduplatform.domain.Category;
import com.example.eduplatform.domain.Course;
import com.example.eduplatform.domain.CourseModule;
import com.example.eduplatform.domain.Lesson;
import com.example.eduplatform.domain.Quiz;
import com.example.eduplatform.domain.Role;
import com.example.eduplatform.domain.User;
import com.example.eduplatform.exception.BusinessRuleException;
import com.example.eduplatform.exception.ResourceNotFoundException;
import com.example.eduplatform.repository.AssignmentRepository;
import com.example.eduplatform.repository.CategoryRepository;
import com.example.eduplatform.repository.CourseModuleRepository;
import com.example.eduplatform.repository.CourseRepository;
import com.example.eduplatform.repository.LessonRepository;
import com.example.eduplatform.repository.QuizRepository;
import com.example.eduplatform.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Единая точка поиска сущностей по id с преобразованием «не найдено» в 404 (принцип DRY).
 * Возвращает управляемые сущности — вызывать только внутри транзакции сервиса.
 */
@Component
@RequiredArgsConstructor
public class EntityLookup {

    private final UserRepository users;
    private final CategoryRepository categories;
    private final CourseRepository courses;
    private final CourseModuleRepository modules;
    private final LessonRepository lessons;
    private final AssignmentRepository assignments;
    private final QuizRepository quizzes;

    public User user(Long id) {
        return users.findById(id).orElseThrow(() -> new ResourceNotFoundException("User", id));
    }

    public User student(Long id) {
        User user = user(id);
        if (user.getRole() != Role.STUDENT) {
            throw new BusinessRuleException("User " + id + " is not a student");
        }
        return user;
    }

    public User teacher(Long id) {
        User user = user(id);
        if (user.getRole() == Role.STUDENT) {
            throw new BusinessRuleException("User " + id + " is not a teacher");
        }
        return user;
    }

    public Category category(Long id) {
        return categories.findById(id).orElseThrow(() -> new ResourceNotFoundException("Category", id));
    }

    public Course course(Long id) {
        return courses.findById(id).orElseThrow(() -> new ResourceNotFoundException("Course", id));
    }

    public CourseModule module(Long id) {
        return modules.findById(id).orElseThrow(() -> new ResourceNotFoundException("Module", id));
    }

    public Lesson lesson(Long id) {
        return lessons.findById(id).orElseThrow(() -> new ResourceNotFoundException("Lesson", id));
    }

    public Assignment assignment(Long id) {
        return assignments.findById(id).orElseThrow(() -> new ResourceNotFoundException("Assignment", id));
    }

    public Quiz quiz(Long id) {
        return quizzes.findById(id).orElseThrow(() -> new ResourceNotFoundException("Quiz", id));
    }
}
