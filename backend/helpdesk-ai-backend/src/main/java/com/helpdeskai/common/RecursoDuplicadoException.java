package com.helpdeskai.common;

/**
 * El dato ya existe (correo de usuario, nombre de categoría...). Se responde 409 Conflict y el
 * mensaje va asociado al campo, para que el formulario lo muestre justo debajo de ese campo.
 */
public class RecursoDuplicadoException extends BusinessException {

    private final String campo;

    public RecursoDuplicadoException(String campo, String message) {
        super(message);
        this.campo = campo;
    }

    public String getCampo() {
        return campo;
    }
}
