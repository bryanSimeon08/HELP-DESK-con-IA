package com.helpdeskai.common;

/**
 * Error de regla de negocio (ej. cerrar un ticket sin documentar la solución).
 */
public class BusinessException extends RuntimeException {
    public BusinessException(String message) {
        super(message);
    }
}
