package com.example.eduplatform.repository;

import com.example.eduplatform.domain.CourseModule;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CourseModuleRepository extends JpaRepository<CourseModule, Long> {

    List<CourseModule> findByCourseIdOrderByOrderIndexAsc(Long courseId);

    boolean existsByCourseIdAndOrderIndex(Long courseId, Integer orderIndex);
}
