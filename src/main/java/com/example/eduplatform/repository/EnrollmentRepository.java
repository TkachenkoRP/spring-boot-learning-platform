package com.example.eduplatform.repository;

import com.example.eduplatform.domain.Enrollment;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EnrollmentRepository extends JpaRepository<Enrollment, Long> {

    @EntityGraph(attributePaths = {"user", "course"})
    List<Enrollment> findByUserIdOrderByIdAsc(Long userId);

    @EntityGraph(attributePaths = {"user", "course"})
    List<Enrollment> findByCourseIdOrderByIdAsc(Long courseId);

    Optional<Enrollment> findByUserIdAndCourseId(Long userId, Long courseId);

    boolean existsByUserIdAndCourseId(Long userId, Long courseId);
}
