package com.helpdeskai.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.util.Date;

/**
 * Genera y valida los JWT de la API (HS256).
 *
 *  - Access token: corto (15 min por defecto). Viaja en "Authorization: Bearer ..." en cada petición.
 *  - Refresh token: largo (7 días). Solo sirve para pedir un access token nuevo en /api/auth/refresh
 *    sin volver a escribir la contraseña. El filtro JWT lo rechaza como access token.
 *
 * El payload solo lleva usuario (sub), rol, tipo de token y fechas: nunca contraseñas ni datos sensibles,
 * porque cualquiera puede leerlo (está codificado en Base64URL, no cifrado).
 */
@Service
public class JwtService {

    static final String TIPO_ACCESS = "access";
    static final String TIPO_REFRESH = "refresh";

    private static final String ISSUER = "smarthelp-api";

    private final SecretKey key;
    private final long expirationMs;
    private final long refreshExpirationMs;

    public JwtService(
            @Value("${app.jwt.secret}") String secretBase64,
            @Value("${app.jwt.expiration-ms}") long expirationMs,
            @Value("${app.jwt.refresh-expiration-ms}") long refreshExpirationMs
    ) {
        // Sin valor por defecto a propósito: arrancar con una clave conocida permitiría fabricar tokens.
        if (secretBase64 == null || secretBase64.isBlank()) {
            throw new IllegalStateException(
                    "Falta la clave JWT: define la variable de entorno JWT_SECRET (genera una con: openssl rand -base64 32).");
        }
        // La clave se configura en Base64 y debe tener al menos 256 bits (32 bytes) para HS256.
        this.key = Keys.hmacShaKeyFor(Decoders.BASE64.decode(secretBase64));
        this.expirationMs = expirationMs;
        this.refreshExpirationMs = refreshExpirationMs;
    }

    public String generarToken(UserDetails user) {
        return construir(user, TIPO_ACCESS, expirationMs);
    }

    public String generarRefreshToken(UserDetails user) {
        return construir(user, TIPO_REFRESH, refreshExpirationMs);
    }

    private String construir(UserDetails user, String tipo, long vigenciaMs) {
        Date ahora = new Date();
        String rol = user.getAuthorities().stream()
                .findFirst()
                .map(a -> a.getAuthority())
                .orElse("");
        return Jwts.builder()
                .issuer(ISSUER)
                .subject(user.getUsername())
                .claim("rol", rol)
                .claim("tipo", tipo)
                .issuedAt(ahora)
                .expiration(new Date(ahora.getTime() + vigenciaMs))
                .signWith(key)
                .compact();
    }

    /**
     * Verifica firma y vencimiento y devuelve el payload.
     *
     * @throws io.jsonwebtoken.ExpiredJwtException  si el token ya venció
     * @throws io.jsonwebtoken.security.SignatureException si la firma no coincide (token alterado)
     * @throws io.jsonwebtoken.MalformedJwtException si el texto no es un JWT
     */
    public Claims extraerClaims(String token) {
        return Jwts.parser()
                .verifyWith(key)
                .requireIssuer(ISSUER)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    public String extraerEmail(String token) {
        return extraerClaims(token).getSubject();
    }

    /** Valida un access token y devuelve el email (subject). Rechaza refresh tokens. */
    public String validarAccessToken(String token) {
        return validarTipo(token, TIPO_ACCESS);
    }

    /** Valida un refresh token y devuelve el email (subject). Rechaza access tokens. */
    public String validarRefreshToken(String token) {
        return validarTipo(token, TIPO_REFRESH);
    }

    private String validarTipo(String token, String tipoEsperado) {
        Claims claims = extraerClaims(token);
        if (!tipoEsperado.equals(claims.get("tipo", String.class))) {
            throw new JwtException("Se esperaba un token de tipo " + tipoEsperado);
        }
        return claims.getSubject();
    }

    public long getExpiracionSegundos() {
        return expirationMs / 1000;
    }
}
