package com.example.eduplatform.service;

import com.example.eduplatform.domain.Enrollment;
import com.example.eduplatform.domain.EnrollmentStatus;
import com.example.eduplatform.domain.QuizSubmission;
import com.example.eduplatform.domain.Submission;
import com.example.eduplatform.domain.User;
import com.example.eduplatform.dto.AnalyticsDtos;
import com.example.eduplatform.repository.EnrollmentRepository;
import com.example.eduplatform.repository.QuizSubmissionRepository;
import com.example.eduplatform.repository.SubmissionRepository;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Аналитика успеваемости студентов. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AnalyticsService {

    private final EnrollmentRepository enrollments;
    private final SubmissionRepository submissions;
    private final QuizSubmissionRepository quizResults;
    private final EntityLookup lookup;

    public AnalyticsDtos.Progress progress(Long userId) {
        User user = lookup.user(userId);
        List<Enrollment> userEnrollments = enrollments.findByUserIdOrderByIdAsc(userId);
        long completed = userEnrollments.stream().filter(e -> e.getStatus() == EnrollmentStatus.COMPLETED).count();

        List<Submission> graded = submissions.findByStudentIdOrderByIdAsc(userId).stream()
                .filter(s -> s.getScore() != null)
                .toList();
        double avgAssignment = graded.stream()
                .mapToDouble(s -> 100.0 * s.getScore() / s.getAssignment().getMaxScore())
                .average()
                .orElse(0);

        List<QuizSubmission> attempts = quizResults.findByStudentIdOrderByIdAsc(userId);
        double avgQuiz = attempts.stream().mapToInt(QuizSubmission::getScore).average().orElse(0);

        return new AnalyticsDtos.Progress(
                user.getId(),
                user.getName(),
                userEnrollments.size(),
                (int) completed,
                graded.size(),
                round(avgAssignment),
                attempts.size(),
                round(avgQuiz));
    }

    /** Рейтинг студентов по среднему баллу за тесты. */
    public List<AnalyticsDtos.LeaderboardEntry> leaderboard(int limit) {
        List<AnalyticsDtos.LeaderboardEntry> entries = new ArrayList<>();
        int rank = 1;
        for (Object[] row : quizResults.leaderboard()) {
            if (rank > limit) {
                break;
            }
            entries.add(new AnalyticsDtos.LeaderboardEntry(
                    rank++,
                    (Long) row[0],
                    (String) row[1],
                    round(((Number) row[2]).doubleValue()),
                    ((Number) row[3]).longValue()));
        }
        return entries;
    }

    private static double round(double value) {
        return Math.round(value * 10) / 10.0;
    }
}
