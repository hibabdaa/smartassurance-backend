package com.smartassurance.exception;

/** Conflit avec une donnée existante : traduit en 409 par {@link GlobalExceptionHandler}. */
public class ConflictException extends RuntimeException {

    public ConflictException(String message) {
        super(message);
    }
}
