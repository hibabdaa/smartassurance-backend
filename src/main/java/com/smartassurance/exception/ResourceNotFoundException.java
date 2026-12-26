package com.smartassurance.exception;

/** Ressource demandée inexistante : traduite en 404 par {@link GlobalExceptionHandler}. */
public class ResourceNotFoundException extends RuntimeException {

    public ResourceNotFoundException(String message) {
        super(message);
    }
}
