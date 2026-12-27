package com.example.eduplatform.dto;

public final class AnalyticsDtos {

    private AnalyticsDtos() {
    }

    public record Progress(
            Long userId,
            String name,
            int enrolledCourses,
            int completedCourses,
            int submittedAssignments,
            double averageAssignmentPercent,
            int quizAttempts,
            double averageQuizScore) {
    }

    public record LeaderboardEntry(int rank, Long userId, String name, double averageQuizScore, long attempts) {
    }
}
