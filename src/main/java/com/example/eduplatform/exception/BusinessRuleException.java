package com.example.eduplatform.exception;

/** Нарушение бизнес-правила (не записан на курс, дедлайн прошёл, неверная роль) -> HTTP 422. */
public class BusinessRuleException extends RuntimeException {

    public BusinessRuleException(String message) {
        super(message);
    }
}
