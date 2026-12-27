package com.example.eduplatform.web;

import com.example.eduplatform.dto.CourseDtos;
import com.example.eduplatform.service.ContentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Учебные материалы: модули курса и уроки. */
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class ContentController {

    private final ContentService service;

    @PostMapping("/courses/{courseId}/modules")
    @ResponseStatus(HttpStatus.CREATED)
    public CourseDtos.ModuleView addModule(
            @PathVariable Long courseId, @Valid @RequestBody CourseDtos.ModuleRequest request) {
        return service.addModule(courseId, request);
    }

    @GetMapping("/modules/{id}")
    public CourseDtos.ModuleView getModule(@PathVariable Long id) {
        return service.getModule(id);
    }

    @PutMapping("/modules/{id}")
    public CourseDtos.ModuleView updateModule(
            @PathVariable Long id, @Valid @RequestBody CourseDtos.ModuleRequest request) {
        return service.updateModule(id, request);
    }

    @DeleteMapping("/modules/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteModule(@PathVariable Long id) {
        service.deleteModule(id);
    }

    @PostMapping("/modules/{moduleId}/lessons")
    @ResponseStatus(HttpStatus.CREATED)
    public CourseDtos.LessonView addLesson(
            @PathVariable Long moduleId, @Valid @RequestBody CourseDtos.LessonRequest request) {
        return service.addLesson(moduleId, request);
    }

    @GetMapping("/lessons/{id}")
    public CourseDtos.LessonView getLesson(@PathVariable Long id) {
        return service.getLesson(id);
    }

    @PutMapping("/lessons/{id}")
    public CourseDtos.LessonView updateLesson(
            @PathVariable Long id, @Valid @RequestBody CourseDtos.LessonRequest request) {
        return service.updateLesson(id, request);
    }

    @DeleteMapping("/lessons/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteLesson(@PathVariable Long id) {
        service.deleteLesson(id);
    }
}
