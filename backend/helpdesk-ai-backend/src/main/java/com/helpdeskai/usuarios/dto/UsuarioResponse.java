package com.helpdeskai.usuarios.dto;

import com.helpdeskai.usuarios.RolUsuario;
import com.helpdeskai.usuarios.Usuario;
import lombok.Builder;
import lombok.Getter;

import java.time.OffsetDateTime;

@Getter
@Builder
public class UsuarioResponse {
    private Long id;
    private String nombre;
    private String email;
    private RolUsuario rol;
    private boolean activo;
    private long ticketsActivos;
    /** Bloqueada ahora mismo por intentos fallidos de inicio de sesión. */
    private boolean bloqueado;

    public static UsuarioResponse desde(Usuario u) {
        return desde(u, 0);
    }

    public static UsuarioResponse desde(Usuario u, long ticketsActivos) {
        return UsuarioResponse.builder()
                .id(u.getId())
                .nombre(u.getNombre())
                .email(u.getEmail())
                .rol(u.getRol())
                .activo(u.isActivo())
                .ticketsActivos(ticketsActivos)
                .bloqueado(u.estaBloqueado(OffsetDateTime.now()))
                .build();
    }
}
