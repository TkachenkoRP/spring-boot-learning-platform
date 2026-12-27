package com.example.eduplatform.web;

import com.example.eduplatform.dto.AssignmentDtos;
import com.example.eduplatform.service.AssignmentService;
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
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class AssignmentController {

    private final AssignmentService service;

    @PostMapping("/lessons/{lessonId}/assignments")
    @ResponseStatus(HttpStatus.CREATED)
    public AssignmentDtos.Response create(
            @PathVariable Long lessonId, @Valid @RequestBody AssignmentDtos.Request request) {
        return service.create(lessonId, request);
    }

    @GetMapping("/lessons/{lessonId}/assignments")
    public List<AssignmentDtos.Response> forLesson(@PathVariable Long lessonId) {
        return service.forLesson(lessonId);
    }

    @GetMapping("/assignments/{id}")
    public AssignmentDtos.Response get(@PathVariable Long id) {
        return service.get(id);
    }

    @PutMapping("/assignments/{id}")
    public AssignmentDtos.Response update(
            @PathVariable Long id, @Valid @RequestBody AssignmentDtos.Request request) {
        return service.update(id, request);
    }

    @DeleteMapping("/assignments/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }

    @PostMapping("/assignments/{id}/submit")
    @ResponseStatus(HttpStatus.CREATED)
    public AssignmentDtos.SubmissionResponse submit(
            @PathVariable Long id, @Valid @RequestBody AssignmentDtos.SubmitRequest request) {
        return service.submit(id, request);
    }

    @GetMapping("/assignments/{id}/submissions")
    public List<AssignmentDtos.SubmissionResponse> submissions(@PathVariable Long id) {
        return service.submissionsFor(id);
    }

    @GetMapping("/submissions/{id}")
    public AssignmentDtos.SubmissionResponse getSubmission(@PathVariable Long id) {
        return service.getSubmission(id);
    }

    @PutMapping("/submissions/{id}/grade")
    public AssignmentDtos.SubmissionResponse grade(
            @PathVariable Long id, @Valid @RequestBody AssignmentDtos.GradeRequest request) {
        return service.grade(id, request);
    }
}
