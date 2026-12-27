package com.example.eduplatform.repository;

import com.example.eduplatform.domain.Course;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Методы с @EntityGraph — один из способов обойти LazyInitializationException:
 * нужные связи загружаются тем же запросом, что и сам курс.
 */
public interface CourseRepository extends JpaRepository<Course, Long> {

    @EntityGraph(attributePaths = {"category", "teacher", "modules"})
    Optional<Course> findDetailedById(Long id);

    @EntityGraph(attributePaths = {"category", "teacher", "tags"})
    List<Course> findAllByOrderByIdAsc();

    @EntityGraph(attributePaths = {"category", "teacher", "tags"})
    List<Course> findByCategoryIdOrderByIdAsc(Long categoryId);

    @EntityGraph(attributePaths = {"category", "teacher", "tags"})
    List<Course> findByTeacherIdOrderByIdAsc(Long teacherId);

    @EntityGraph(attributePaths = {"category", "teacher"})
    List<Course> findByTagsIdOrderByIdAsc(Long tagId);

    boolean existsByCategoryId(Long categoryId);

    boolean existsByTeacherId(Long teacherId);
}
