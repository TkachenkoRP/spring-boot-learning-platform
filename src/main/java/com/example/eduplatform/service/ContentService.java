package com.example.eduplatform.service;

import com.example.eduplatform.domain.Course;
import com.example.eduplatform.domain.CourseModule;
import com.example.eduplatform.domain.Lesson;
import com.example.eduplatform.dto.CourseDtos;
import com.example.eduplatform.exception.DuplicateResourceException;
import com.example.eduplatform.repository.CourseModuleRepository;
import com.example.eduplatform.repository.LessonRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Управление учебными материалами: модули курса и уроки модуля. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ContentService {

    private final CourseModuleRepository modules;
    private final LessonRepository lessons;
    private final EntityLookup lookup;

    @Transactional
    public CourseDtos.ModuleView addModule(Long courseId, CourseDtos.ModuleRequest request) {
        Course course = lookup.course(courseId);
        if (modules.existsByCourseIdAndOrderIndex(courseId, request.orderIndex())) {
            throw new DuplicateResourceException(
                    "Course " + courseId + " already has a module with order index " + request.orderIndex());
        }
        CourseModule module = new CourseModule();
        module.setTitle(request.title());
        module.setOrderIndex(request.orderIndex());
        module.setDescription(request.description());
        course.addModule(module);
        return CourseDtos.ModuleView.from(modules.save(module));
    }

    public CourseDtos.ModuleView getModule(Long moduleId) {
        return CourseDtos.ModuleView.from(lookup.module(moduleId));
    }

    @Transactional
    public CourseDtos.ModuleView updateModule(Long moduleId, CourseDtos.ModuleRequest request) {
        CourseModule module = lookup.module(moduleId);
        if (!module.getOrderIndex().equals(request.orderIndex())
                && modules.existsByCourseIdAndOrderIndex(module.getCourse().getId(), request.orderIndex())) {
            throw new DuplicateResourceException("Order index " + request.orderIndex() + " is already used");
        }
        module.setTitle(request.title());
        module.setOrderIndex(request.orderIndex());
        module.setDescription(request.description());
        return CourseDtos.ModuleView.from(module);
    }

    @Transactional
    public void deleteModule(Long moduleId) {
        modules.delete(lookup.module(moduleId));
    }

    @Transactional
    public CourseDtos.LessonView addLesson(Long moduleId, CourseDtos.LessonRequest request) {
        CourseModule module = lookup.module(moduleId);
        Lesson lesson = new Lesson();
        applyLesson(lesson, request);
        module.addLesson(lesson);
        return CourseDtos.LessonView.from(lessons.save(lesson));
    }

    public CourseDtos.LessonView getLesson(Long lessonId) {
        return CourseDtos.LessonView.from(lookup.lesson(lessonId));
    }

    @Transactional
    public CourseDtos.LessonView updateLesson(Long lessonId, CourseDtos.LessonRequest request) {
        Lesson lesson = lookup.lesson(lessonId);
        applyLesson(lesson, request);
        return CourseDtos.LessonView.from(lesson);
    }

    @Transactional
    public void deleteLesson(Long lessonId) {
        lessons.delete(lookup.lesson(lessonId));
    }

    private void applyLesson(Lesson lesson, CourseDtos.LessonRequest request) {
        lesson.setTitle(request.title());
        lesson.setContent(request.content());
        lesson.setVideoUrl(request.videoUrl());
    }
}
