package com.example.eduplatform.repository;

import com.example.eduplatform.domain.Quiz;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface QuizRepository extends JpaRepository<Quiz, Long> {

    @EntityGraph(attributePaths = {"questions"})
    Optional<Quiz> findWithQuestionsById(Long id);

    Optional<Quiz> findByModuleId(Long moduleId);
}
