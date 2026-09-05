package com.helpdeskai.usuarios.dto;

import com.helpdeskai.usuarios.RolUsuario;
import com.helpdeskai.usuarios.Usuario;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class UsuarioResponse {
    private Long id;
    private String nombre;
    private String email;
    private RolUsuario rol;

    public static UsuarioResponse desde(Usuario u) {
        return UsuarioResponse.builder()
                .id(u.getId())
                .nombre(u.getNombre())
                .email(u.getEmail())
                .rol(u.getRol())
                .build();
    }
}
