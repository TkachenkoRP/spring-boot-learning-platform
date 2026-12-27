package com.example.eduplatform.repository;

import com.example.eduplatform.domain.AnswerOption;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AnswerOptionRepository extends JpaRepository<AnswerOption, Long> {

    List<AnswerOption> findByQuestionIdOrderByIdAsc(Long questionId);
}
