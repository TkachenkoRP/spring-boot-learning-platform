package com.example.eduplatform.exception;

/** Сущность не найдена -> HTTP 404. */
public class ResourceNotFoundException extends RuntimeException {

    public ResourceNotFoundException(String entity, Object id) {
        super(entity + " with id " + id + " not found");
    }
}
