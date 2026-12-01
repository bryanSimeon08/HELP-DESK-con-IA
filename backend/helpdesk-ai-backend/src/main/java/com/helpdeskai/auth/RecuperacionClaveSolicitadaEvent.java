package com.helpdeskai.auth;

/**
 * Se pidió un enlace para restablecer la contraseña. El correo se envía después del commit y en
 * segundo plano: la respuesta de la API tarda lo mismo exista o no la cuenta.
 */
public record RecuperacionClaveSolicitadaEvent(String email, String nombre, String enlace, long minutosVigencia) {

    // El enlace lleva el token: que nunca termine escrito en un log por un toString().
    @Override
    public String toString() {
        return "RecuperacionClaveSolicitadaEvent[email=" + email + "]";
    }
}
