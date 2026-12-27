package com.example.eduplatform.web;

import com.example.eduplatform.dto.AnalyticsDtos;
import com.example.eduplatform.dto.AssignmentDtos;
import com.example.eduplatform.dto.EnrollmentDtos;
import com.example.eduplatform.dto.NotificationDto;
import com.example.eduplatform.dto.QuizDtos;
import com.example.eduplatform.service.AnalyticsService;
import com.example.eduplatform.service.AssignmentService;
import com.example.eduplatform.service.EnrollmentService;
import com.example.eduplatform.service.NotificationService;
import com.example.eduplatform.service.QuizService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Представления «глазами пользователя»: его курсы, задания, результаты, прогресс, уведомления. */
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class StudentActivityController {

    private final EnrollmentService enrollments;
    private final AssignmentService assignments;
    private final QuizService quizzes;
    private final AnalyticsService analytics;
    private final NotificationService notifications;

    @GetMapping("/users/{id}/courses")
    public List<EnrollmentDtos.Response> courses(@PathVariable Long id) {
        return enrollments.forUser(id);
    }

    @GetMapping("/users/{id}/assignments")
    public List<AssignmentDtos.StudentAssignmentView> assignments(@PathVariable Long id) {
        return assignments.forStudent(id);
    }

    @GetMapping("/users/{id}/submissions")
    public List<AssignmentDtos.SubmissionResponse> submissions(@PathVariable Long id) {
        return assignments.submissionsOf(id);
    }

    @GetMapping("/users/{id}/quiz-results")
    public List<QuizDtos.ResultResponse> quizResults(@PathVariable Long id) {
        return quizzes.resultsOfStudent(id);
    }

    @GetMapping("/users/{id}/progress")
    public AnalyticsDtos.Progress progress(@PathVariable Long id) {
        return analytics.progress(id);
    }

    @GetMapping("/users/{id}/notifications")
    public List<NotificationDto> notifications(@PathVariable Long id) {
        return notifications.forUser(id);
    }

    @PostMapping("/notifications/{id}/read")
    public NotificationDto markRead(@PathVariable Long id) {
        return notifications.markRead(id);
    }

    @GetMapping("/analytics/leaderboard")
    public List<AnalyticsDtos.LeaderboardEntry> leaderboard(@RequestParam(defaultValue = "10") int limit) {
        return analytics.leaderboard(limit);
    }
}
