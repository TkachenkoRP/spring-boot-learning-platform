package com.example.eduplatform.repository;

import com.example.eduplatform.domain.CourseReview;
import java.util.List;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CourseReviewRepository extends JpaRepository<CourseReview, Long> {

    @EntityGraph(attributePaths = {"student", "course"})
    List<CourseReview> findByCourseIdOrderByIdDesc(Long courseId);

    boolean existsByCourseIdAndStudentId(Long courseId, Long studentId);

    @Query("select avg(r.rating) from CourseReview r where r.course.id = :courseId")
    Double averageRating(@Param("courseId") Long courseId);
}
