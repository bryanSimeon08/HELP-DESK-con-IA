package com.helpdeskai.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.MalformedJwtException;
import io.jsonwebtoken.security.SignatureException;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/** Prueba unitaria del JwtService (sin Spring): anatomía, claims, firma y vencimiento. */
class JwtServiceTest {

    // Clave de prueba en Base64 (32 bytes = 256 bits). Nunca usar en producción.
    static final String SECRET = "dXRwLXNlc2lvbjktand0LWNsYXZlLWRlbW8tMjU2Yml0cy0yMDI2";
    static final String OTRO_SECRET = "b3RyYS1jbGF2ZS1kaXN0aW50YS1kZS0yNTYtYml0cy0xMjM0NTY=";

    final JwtService jwt = new JwtService(SECRET, 900_000, 604_800_000);

    final UserDetails tecnico = User.withUsername("tecnico1@smarthelp.com").password("x").roles("TECNICO").build();

    @Test
    void generaTokenValidoConTresPartesYClaims() {
        String token = jwt.generarToken(tecnico);

        assertEquals(3, token.split("\\.").length, "header.payload.signature");
        Claims claims = jwt.extraerClaims(token);
        assertEquals("tecnico1@smarthelp.com", claims.getSubject());
        assertEquals("ROLE_TECNICO", claims.get("rol", String.class));
        assertEquals("access", claims.get("tipo", String.class));
        assertTrue(claims.getExpiration().after(claims.getIssuedAt()));
    }

    @Test
    void elAccessTokenDura15Minutos() {
        Claims claims = jwt.extraerClaims(jwt.generarToken(tecnico));
        long duracionMs = claims.getExpiration().getTime() - claims.getIssuedAt().getTime();
        assertEquals(900_000, duracionMs);
        assertEquals(900, jwt.getExpiracionSegundos());
    }

    @Test
    void tokenVencidoLanzaExpiredJwtException() {
        String vencido = new JwtService(SECRET, -1000, -1000).generarToken(tecnico);
        assertThrows(ExpiredJwtException.class, () -> jwt.extraerClaims(vencido));
    }

    @Test
    void tokenFirmadoConOtraClaveLanzaSignatureException() {
        String ajeno = new JwtService(OTRO_SECRET, 900_000, 900_000).generarToken(tecnico);
        assertThrows(SignatureException.class, () -> jwt.extraerClaims(ajeno));
    }

    @Test
    void textoQueNoEsJwtLanzaMalformedJwtException() {
        assertThrows(MalformedJwtException.class, () -> jwt.extraerClaims("esto.no.es-un-jwt"));
    }

    @Test
    void accessYRefreshNoSonIntercambiables() {
        String access = jwt.generarToken(tecnico);
        String refresh = jwt.generarRefreshToken(tecnico, UUID.randomUUID());

        assertEquals("tecnico1@smarthelp.com", jwt.validarAccessToken(access));
        assertEquals("tecnico1@smarthelp.com", jwt.validarRefreshToken(refresh));
        assertThrows(JwtException.class, () -> jwt.validarAccessToken(refresh));
        assertThrows(JwtException.class, () -> jwt.validarRefreshToken(access));
    }

    @Test
    void losTokensLlevanLaSesionYElRefreshNoExisteSinElla() {
        UUID sesion = UUID.randomUUID();
        assertEquals(sesion, jwt.leerAccessToken(jwt.generarToken(tecnico, sesion)).sesion());
        assertEquals(sesion, jwt.leerRefreshToken(jwt.generarRefreshToken(tecnico, sesion)).sesion());
        assertNull(jwt.leerAccessToken(jwt.generarToken(tecnico)).sesion());
        assertThrows(IllegalArgumentException.class, () -> jwt.generarRefreshToken(tecnico, null));
    }

    @Test
    void elPayloadNoContieneLaContrasena() {
        Claims claims = jwt.extraerClaims(jwt.generarToken(tecnico));
        assertFalse(claims.containsKey("password"));
    }

    @Test
    void sinClaveConfiguradaNoArrancaYExplicaComoResolverlo() {
        // Antes había una clave por defecto en application.yml: quien la viera podía fabricar tokens de ADMIN.
        IllegalStateException error = assertThrows(IllegalStateException.class,
                () -> new JwtService("", 900_000, 604_800_000));
        assertTrue(error.getMessage().contains("JWT_SECRET"));
        assertThrows(IllegalStateException.class, () -> new JwtService(null, 900_000, 604_800_000));
    }
}
