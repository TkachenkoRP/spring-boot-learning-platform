package com.example.eduplatform.repository;

import com.example.eduplatform.domain.Submission;
import java.util.List;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SubmissionRepository extends JpaRepository<Submission, Long> {

    boolean existsByAssignmentIdAndStudentId(Long assignmentId, Long studentId);

    @EntityGraph(attributePaths = {"assignment", "student"})
    List<Submission> findByAssignmentIdOrderByIdAsc(Long assignmentId);

    @EntityGraph(attributePaths = {"assignment", "student"})
    List<Submission> findByStudentIdOrderByIdAsc(Long studentId);
}
