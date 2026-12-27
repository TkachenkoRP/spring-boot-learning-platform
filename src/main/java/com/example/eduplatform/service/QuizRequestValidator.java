package com.example.eduplatform.service;

import com.example.eduplatform.domain.QuestionType;
import com.example.eduplatform.dto.QuizDtos;
import com.example.eduplatform.exception.BusinessRuleException;

/** Семантическая проверка структуры теста (дополняет декларативную Bean Validation). */
public final class QuizRequestValidator {

    private QuizRequestValidator() {
    }

    public static void validate(QuizDtos.Request request) {
        int index = 1;
        for (QuizDtos.QuestionRequest question : request.questions()) {
            if (question.options().size() < 2) {
                throw new BusinessRuleException("Question #" + index + " must have at least 2 options");
            }
            long correct = question.options().stream().filter(QuizDtos.OptionRequest::correct).count();
            if (question.type() == QuestionType.SINGLE_CHOICE && correct != 1) {
                throw new BusinessRuleException("Question #" + index + " (SINGLE_CHOICE) must have exactly 1 correct option");
            }
            if (question.type() == QuestionType.MULTIPLE_CHOICE && correct < 1) {
                throw new BusinessRuleException("Question #" + index + " (MULTIPLE_CHOICE) must have at least 1 correct option");
            }
            index++;
        }
    }
}
