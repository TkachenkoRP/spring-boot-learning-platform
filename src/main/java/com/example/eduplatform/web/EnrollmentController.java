package com.example.eduplatform.web;

import com.example.eduplatform.dto.EnrollmentDtos;
import com.example.eduplatform.service.EnrollmentService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/courses/{courseId}")
@RequiredArgsConstructor
public class EnrollmentController {

    private final EnrollmentService service;

    @PostMapping("/enroll")
    @ResponseStatus(HttpStatus.CREATED)
    public EnrollmentDtos.Response enroll(@PathVariable Long courseId, @RequestParam("user") Long userId) {
        return service.enroll(courseId, userId);
    }

    @DeleteMapping("/enroll")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void unenroll(@PathVariable Long courseId, @RequestParam("user") Long userId) {
        service.unenroll(courseId, userId);
    }

    @PostMapping("/complete")
    public EnrollmentDtos.Response complete(@PathVariable Long courseId, @RequestParam("user") Long userId) {
        return service.complete(courseId, userId);
    }

    @GetMapping("/students")
    public List<EnrollmentDtos.Response> students(@PathVariable Long courseId) {
        return service.forCourse(courseId);
    }
}
