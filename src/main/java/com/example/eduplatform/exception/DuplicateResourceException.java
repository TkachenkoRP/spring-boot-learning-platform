package com.example.eduplatform.exception;

/** Нарушение уникальности (повторная запись, повторное решение, дубль e-mail) -> HTTP 409. */
public class DuplicateResourceException extends RuntimeException {

    public DuplicateResourceException(String message) {
        super(message);
    }
}
