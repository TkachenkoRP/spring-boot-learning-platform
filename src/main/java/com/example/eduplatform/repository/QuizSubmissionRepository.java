package com.example.eduplatform.repository;

import com.example.eduplatform.domain.QuizSubmission;
import java.util.List;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface QuizSubmissionRepository extends JpaRepository<QuizSubmission, Long> {

    @EntityGraph(attributePaths = {"quiz", "student"})
    List<QuizSubmission> findByQuizIdOrderByIdAsc(Long quizId);

    @EntityGraph(attributePaths = {"quiz", "student"})
    List<QuizSubmission> findByStudentIdOrderByIdAsc(Long studentId);

    /** Строки: [studentId (Long), studentName (String), avgScore (Double), attempts (Long)]. */
    @Query("""
            select qs.student.id, qs.student.name, avg(qs.score), count(qs)
            from QuizSubmission qs
            group by qs.student.id, qs.student.name
            order by avg(qs.score) desc, qs.student.id
            """)
    List<Object[]> leaderboard();
}
