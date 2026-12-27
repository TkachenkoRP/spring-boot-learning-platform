package com.example.eduplatform.web;

import com.example.eduplatform.dto.CourseDtos;
import com.example.eduplatform.service.CourseService;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/courses")
@RequiredArgsConstructor
public class CourseController {

    private final CourseService service;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CourseDtos.Summary create(@Valid @RequestBody CourseDtos.Request request) {
        return service.create(request);
    }

    @GetMapping
    public List<CourseDtos.Summary> list(
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) Long teacherId,
            @RequestParam(required = false) Long tagId) {
        return service.list(categoryId, teacherId, tagId);
    }

    @GetMapping("/{id}")
    public CourseDtos.Details get(@PathVariable Long id) {
        return service.get(id);
    }

    @PutMapping("/{id}")
    public CourseDtos.Summary update(@PathVariable Long id, @Valid @RequestBody CourseDtos.Request request) {
        return service.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }
}
