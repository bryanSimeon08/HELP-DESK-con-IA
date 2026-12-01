package com.helpdeskai.auth;

import com.helpdeskai.auth.dto.LoginRequest;
import com.helpdeskai.auth.dto.LoginResponse;
import com.helpdeskai.auth.dto.OlvideClaveRequest;
import com.helpdeskai.auth.dto.RefreshRequest;
import com.helpdeskai.auth.dto.RestablecerClaveRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * Autenticación con JWT (stateless) y recuperación de la contraseña. Todo es público (/api/auth/**).
 *
 *  POST /api/auth/login              { email, password }  → 200 con access + refresh token
 *                                                          → 400 si faltan campos (@Valid)
 *                                                          → 401 si las credenciales son incorrectas
 *                                                          → 429 si la cuenta está bloqueada por intentos
 *  POST /api/auth/refresh            { refreshToken }     → 200 con un access token nuevo
 *                                                          → 401 si venció, es inválido o se cerró la sesión
 *  POST /api/auth/logout             { refreshToken }     → 204: la sesión queda revocada
 *  POST /api/auth/olvide-clave       { email }            → 202 siempre (no revela si el correo existe)
 *  POST /api/auth/restablecer-clave  { token, claveNueva, confirmarClave } → 204, o 400 si el enlace no sirve
 */
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final SesionService sesionService;
    private final RecuperacionClaveService recuperacionClaveService;

    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        return ResponseEntity.ok(sesionService.iniciarSesion(request.getEmail().trim(), request.getPassword()));
    }

    @PostMapping("/refresh")
    public ResponseEntity<LoginResponse> refresh(@Valid @RequestBody RefreshRequest request) {
        return ResponseEntity.ok(sesionService.renovar(request.getRefreshToken()));
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(@Valid @RequestBody RefreshRequest request) {
        sesionService.cerrarSesion(request.getRefreshToken());
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/olvide-clave")
    public ResponseEntity<Map<String, String>> olvideClave(@Valid @RequestBody OlvideClaveRequest request) {
        recuperacionClaveService.solicitar(request.getEmail());
        return ResponseEntity.accepted().body(Map.of("mensaje",
                "Si el correo pertenece a una cuenta activa, te enviamos un enlace para crear una contraseña nueva."));
    }

    @PostMapping("/restablecer-clave")
    public ResponseEntity<Void> restablecerClave(@Valid @RequestBody RestablecerClaveRequest request) {
        recuperacionClaveService.restablecer(request.getToken(), request.getClaveNueva());
        return ResponseEntity.noContent().build();
    }
}
