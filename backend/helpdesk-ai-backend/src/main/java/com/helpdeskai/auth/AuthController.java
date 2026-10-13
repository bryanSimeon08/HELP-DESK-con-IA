package com.helpdeskai.auth;

import com.helpdeskai.auth.dto.LoginRequest;
import com.helpdeskai.auth.dto.LoginResponse;
import com.helpdeskai.auth.dto.RefreshRequest;
import com.helpdeskai.security.CustomUserDetailsService;
import com.helpdeskai.security.JwtService;
import io.jsonwebtoken.JwtException;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Autenticación con JWT (stateless).
 *
 *  POST /api/auth/login    { email, password }  → 200 con access + refresh token
 *                                                → 400 si faltan campos (validación @Valid)
 *                                                → 401 si las credenciales son incorrectas
 *  POST /api/auth/refresh  { refreshToken }     → 200 con un access token nuevo
 *                                                → 401 si el refresh token venció o es inválido
 */
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final CustomUserDetailsService userDetailsService;

    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        UserDetails usuario;
        try {
            // Usa el UserDetailsService (usuarios de la BD) y BCrypt para comparar la contraseña.
            usuario = (UserDetails) authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(request.getEmail(), request.getPassword())
            ).getPrincipal();
        } catch (AuthenticationException e) {
            throw new BadCredentialsException("Credenciales inválidas");
        }

        return ResponseEntity.ok(respuestaPara(usuario, jwtService.generarRefreshToken(usuario)));
    }

    @PostMapping("/refresh")
    public ResponseEntity<LoginResponse> refresh(@Valid @RequestBody RefreshRequest request) {
        UserDetails usuario;
        try {
            String email = jwtService.validarRefreshToken(request.getRefreshToken());
            usuario = userDetailsService.loadUserByUsername(email);
        } catch (JwtException | IllegalArgumentException | UsernameNotFoundException e) {
            throw new BadCredentialsException("Sesión expirada. Inicia sesión nuevamente.");
        }
        if (!usuario.isEnabled()) {
            throw new BadCredentialsException("Usuario desactivado");
        }

        // Se reutiliza el mismo refresh token hasta que venza.
        return ResponseEntity.ok(respuestaPara(usuario, request.getRefreshToken()));
    }

    private LoginResponse respuestaPara(UserDetails usuario, String refreshToken) {
        String rol = usuario.getAuthorities().iterator().next().getAuthority().replace("ROLE_", "");
        return new LoginResponse(
                jwtService.generarToken(usuario),
                "Bearer",
                jwtService.getExpiracionSegundos(),
                refreshToken,
                usuario.getUsername(),
                rol
        );
    }
}
