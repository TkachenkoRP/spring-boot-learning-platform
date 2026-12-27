package com.example.eduplatform.web;

import com.example.eduplatform.dto.QuizDtos;
import com.example.eduplatform.service.QuizService;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class QuizController {

    private final QuizService service;

    @PostMapping("/modules/{moduleId}/quiz")
    @ResponseStatus(HttpStatus.CREATED)
    public QuizDtos.View create(@PathVariable Long moduleId, @Valid @RequestBody QuizDtos.Request request) {
        return service.create(moduleId, request);
    }

    @GetMapping("/quizzes/{id}")
    public QuizDtos.View get(@PathVariable Long id) {
        return service.get(id);
    }

    @DeleteMapping("/quizzes/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }

    @PostMapping("/quizzes/{id}/attempts")
    @ResponseStatus(HttpStatus.CREATED)
    public QuizDtos.ResultResponse attempt(
            @PathVariable Long id, @Valid @RequestBody QuizDtos.AttemptRequest request) {
        return service.attempt(id, request);
    }

    @GetMapping("/quizzes/{id}/results")
    public List<QuizDtos.ResultResponse> results(@PathVariable Long id) {
        return service.resultsOfQuiz(id);
    }

    @GetMapping("/quizzes/{id}/stats")
    public QuizDtos.Stats stats(@PathVariable Long id) {
        return service.stats(id);
    }
}
