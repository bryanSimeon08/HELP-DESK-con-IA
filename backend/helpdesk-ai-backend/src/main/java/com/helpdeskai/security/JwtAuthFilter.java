package com.helpdeskai.security;

import com.helpdeskai.auth.SesionRepository;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.lang.NonNull;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.OffsetDateTime;

@Component
@RequiredArgsConstructor
public class JwtAuthFilter extends OncePerRequestFilter {

    /** Atributo de la petición con el id de la sesión del token (lo usa "cambiar mi contraseña"). */
    public static final String ATRIBUTO_SESION = "smarthelp.sesion";

    private final JwtService jwtService;
    private final CustomUserDetailsService userDetailsService;
    private final SesionRepository sesionRepository;

    @Override
    protected void doFilterInternal(
            @NonNull HttpServletRequest request,
            @NonNull HttpServletResponse response,
            @NonNull FilterChain filterChain
    ) throws ServletException, IOException {

        String authHeader = request.getHeader("Authorization");

        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            filterChain.doFilter(request, response);
            return;
        }

        String jwt = authHeader.substring(7);

        try {
            // Verifica firma, vencimiento y que sea un access token (un refresh token no sirve aquí).
            JwtService.TokenLeido token = jwtService.leerAccessToken(jwt);

            // Sesión revocada (salió, cambió su contraseña, lo desactivaron): el token ya no sirve.
            boolean sesionValida = token.sesion() == null
                    || sesionRepository.existsByIdAndFechaRevocacionIsNullAndFechaExpiracionAfter(token.sesion(), OffsetDateTime.now());

            if (sesionValida && token.email() != null && SecurityContextHolder.getContext().getAuthentication() == null) {
                UserDetails userDetails = userDetailsService.loadUserByUsername(token.email());

                // Un usuario desactivado por el administrador pierde el acceso aunque su token siga vigente.
                if (userDetails.isEnabled()) {
                    UsernamePasswordAuthenticationToken authToken = new UsernamePasswordAuthenticationToken(
                            userDetails, null, userDetails.getAuthorities()
                    );
                    authToken.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                    SecurityContextHolder.getContext().setAuthentication(authToken);
                    if (token.sesion() != null) {
                        request.setAttribute(ATRIBUTO_SESION, token.sesion());
                    }
                }
            }
        } catch (JwtException | IllegalArgumentException | UsernameNotFoundException e) {
            // Token vencido (ExpiredJwtException), alterado (SignatureException), mal formado
            // o de un usuario que ya no existe: la petición sigue SIN autenticar. Si la ruta es
            // pública funciona igual; si es protegida, el entry point responde 401 en JSON.
            SecurityContextHolder.clearContext();
        }

        filterChain.doFilter(request, response);
    }
}
