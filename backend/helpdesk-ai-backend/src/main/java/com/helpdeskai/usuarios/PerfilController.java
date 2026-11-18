package com.helpdeskai.usuarios;

import com.helpdeskai.usuarios.dto.UsuarioResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * GET /api/perfil: cualquier usuario autenticado (técnico o administrador) consulta sus propios
 * datos. Sin token válido el filtro JWT deja la petición sin usuario y Spring Security responde 401.
 */
@RestController
@RequestMapping("/api/perfil")
@RequiredArgsConstructor
public class PerfilController {

    private final UsuarioService usuarioService;

    @GetMapping
    public UsuarioResponse perfil(Authentication authentication) {
        return usuarioService.perfil(authentication.getName());
    }
}
