package com.todoteg.exception;

/**
 * Refresh token inválido o expirado. Se traduce a 401 en GlobalExceptionHandler.
 */
public class InvalidTokenException extends RuntimeException {

    public InvalidTokenException(String message) {
        super(message);
    }
}
