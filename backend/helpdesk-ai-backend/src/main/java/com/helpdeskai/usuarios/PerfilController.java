package com.helpdeskai.usuarios;

import com.helpdeskai.security.JwtAuthFilter;
import com.helpdeskai.usuarios.dto.CambiarClaveRequest;
import com.helpdeskai.usuarios.dto.UsuarioResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

/**
 * La cuenta del usuario con sesión (técnico o administrador). Sin token válido el filtro JWT deja
 * la petición sin usuario y Spring Security responde 401.
 *
 *  GET /api/perfil        → sus datos
 *  PUT /api/perfil/clave  → cambia su contraseña (204). 400 si la actual no es correcta.
 *                           Cierra sus otras sesiones; la del navegador actual sigue abierta.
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

    @PutMapping("/clave")
    public ResponseEntity<Void> cambiarClave(@Valid @RequestBody CambiarClaveRequest request,
                                             Authentication authentication,
                                             @RequestAttribute(name = JwtAuthFilter.ATRIBUTO_SESION, required = false) UUID sesion) {
        usuarioService.cambiarMiClave(authentication.getName(), sesion, request);
        return ResponseEntity.noContent().build();
    }
}
