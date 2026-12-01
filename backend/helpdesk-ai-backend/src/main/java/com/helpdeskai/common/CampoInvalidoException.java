package com.helpdeskai.common;

/**
 * Un dato que pasó la validación de formato (@Valid) pero el servidor rechaza al revisarlo
 * contra la base (p. ej. "la contraseña actual no es correcta"). Se responde 400 con el mensaje
 * en "errores" bajo ese campo, igual que un error de @Valid, para que el formulario lo muestre ahí.
 */
public class CampoInvalidoException extends RuntimeException {

    private final String campo;

    public CampoInvalidoException(String campo, String message) {
        super(message);
        this.campo = campo;
    }

    public String getCampo() {
        return campo;
    }
}
