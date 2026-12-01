package com.helpdeskai.common;

/**
 * Se superó un límite de intentos (p. ej. la cuenta se bloqueó tras varias contraseñas
 * incorrectas). Se responde 429 Too Many Requests con la cabecera Retry-After.
 */
public class DemasiadosIntentosException extends RuntimeException {

    private final long segundosParaReintentar;

    public DemasiadosIntentosException(String message, long segundosParaReintentar) {
        super(message);
        this.segundosParaReintentar = Math.max(1, segundosParaReintentar);
    }

    public long getSegundosParaReintentar() {
        return segundosParaReintentar;
    }
}
