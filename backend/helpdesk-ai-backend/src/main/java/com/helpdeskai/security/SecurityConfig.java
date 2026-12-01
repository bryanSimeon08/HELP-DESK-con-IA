package com.helpdeskai.security;

import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    private final JwtAuthFilter jwtAuthFilter;
    private final CustomUserDetailsService userDetailsService;
    private final RespuestasSeguridad respuestasSeguridad;

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
                // API REST sin sesión ni cookies de login: el token viaja en la cabecera, no hay CSRF que proteger.
                .csrf(csrf -> csrf.disable())
                // Usa el bean CorsConfigurationSource de CorsConfig. Sin esto, el preflight OPTIONS
                // (que nunca lleva token) recibiría 401 y el navegador mostraría un error de CORS.
                .cors(Customizer.withDefaults())
                .sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                // Las reglas se evalúan de arriba hacia abajo y gana la PRIMERA que coincide:
                // primero lo más específico, al final anyRequest() como regla de respaldo.
                // Los endpoints sensibles además llevan @PreAuthorize en el controlador
                // (seguridad por RUTA aquí + seguridad por MÉTODO allá).
                .authorizeHttpRequests(auth -> auth
                        // ---------- Público (sin login) ----------
                        // Página interna de errores de Spring: si no es pública, cualquier
                        // excepción no controlada terminaría disfrazada de 401.
                        .requestMatchers("/error").permitAll()
                        .requestMatchers("/api/auth/**").permitAll()
                        .requestMatchers("/api/tickets/seguimiento/**").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/tickets").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/categorias", "/api/categorias/**").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/privacidad").permitAll()
                        .requestMatchers("/swagger-ui/**", "/swagger-ui.html", "/v3/api-docs/**").permitAll()
                        // Healthcheck (solo "UP"/"DOWN", sin detalles). En Docker nginx no lo publica.
                        .requestMatchers(HttpMethod.GET, "/actuator/health", "/actuator/health/**").permitAll()
                        // WebSocket: el solicitante (sin login) también debe poder conectarse al chat en vivo.
                        // Qué canales puede escuchar lo controla FiltroCanalesWebSocket.
                        .requestMatchers("/ws/**").permitAll()
                        // Adjuntos guardados en disco: la URL lleva un UUID imposible de adivinar
                        // (un <img> no puede enviar el JWT, y el solicitante no tiene cuenta).
                        .requestMatchers(HttpMethod.GET, "/archivos/**").permitAll()

                        // ---------- Solo ADMIN ----------
                        .requestMatchers("/api/dashboard/**").hasRole("ADMIN")
                        .requestMatchers("/api/usuarios/**").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.POST, "/api/categorias").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.PUT, "/api/categorias/**").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.DELETE, "/api/categorias/**").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.PUT, "/api/tickets/*/asignar").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.POST, "/api/tickets/cerrar-resueltos").hasRole("ADMIN")

                        // ---------- ADMIN o TÉCNICO ----------
                        .requestMatchers("/api/tickets/**").hasAnyRole("ADMIN", "TECNICO")

                        .anyRequest().authenticated()
                )
                // Sin esto, Spring responde 403 también cuando NO hay token. Así queda:
                // 401 = no autenticado, 403 = autenticado pero sin el rol necesario.
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint(respuestasSeguridad.noAutenticado())
                        .accessDeniedHandler(respuestasSeguridad.accesoDenegado())
                )
                .authenticationProvider(authenticationProvider())
                .addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    @Bean
    public DaoAuthenticationProvider authenticationProvider() {
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider(userDetailsService);
        provider.setPasswordEncoder(passwordEncoder());
        return provider;
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration config) throws Exception {
        return config.getAuthenticationManager();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

}
