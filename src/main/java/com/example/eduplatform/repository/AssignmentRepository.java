package com.example.eduplatform.repository;

import com.example.eduplatform.domain.Assignment;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AssignmentRepository extends JpaRepository<Assignment, Long> {

    List<Assignment> findByLessonIdOrderByIdAsc(Long lessonId);

    /** Все задания курсов, на которые записан студент. */
    @Query("""
            select a from Assignment a
            where a.lesson.module.course.id in (
                select e.course.id from Enrollment e where e.user.id = :userId)
            order by a.id
            """)
    List<Assignment> findForStudent(@Param("userId") Long userId);
}
