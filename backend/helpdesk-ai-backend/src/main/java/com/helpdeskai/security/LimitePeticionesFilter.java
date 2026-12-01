package com.helpdeskai.security;

import com.helpdeskai.common.RespuestaError;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.lang.NonNull;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Clock;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;

/**
 * Límite de peticiones por IP para las rutas PÚBLICAS que escriben datos o prueban credenciales.
 *
 * Esas rutas no piden login y cada una tiene un costo: crear un ticket envía un correo y llama
 * a la IA; cada mensaje del solicitante hace que la IA responda; cada adjunto ocupa disco; el
 * login permite adivinar contraseñas y "olvidé mi contraseña" envía correos.
 * Sin límite, un script podría mandar miles de correos desde nuestra cuenta o agotar la cuota
 * de la API de IA. Al pasar el límite se responde 429 (Too Many Requests).
 *
 * Es un contador en memoria por "ventana fija" (por defecto 10 minutos): suficiente para una
 * sola instancia del backend. Si el backend queda detrás de un proxy (Nginx, Render, etc.),
 * configurar server.forward-headers-strategy=native para que getRemoteAddr() sea la IP real.
 */
@Component
public class LimitePeticionesFilter extends OncePerRequestFilter {

    /** Cuántas peticiones de un método + ruta acepta cada IP por ventana. */
    record Regla(String nombre, String metodo, Pattern ruta, int maximo) {
    }

    private record Ventana(long inicioMs, int cuenta) {
    }

    private final List<Regla> reglas;
    private final long ventanaMs;
    private final Clock reloj;
    private final ConcurrentHashMap<String, Ventana> ventanas = new ConcurrentHashMap<>();

    @Autowired
    public LimitePeticionesFilter(
            @Value("${app.limites.tickets-por-ip:5}") int tickets,
            @Value("${app.limites.comentarios-por-ip:20}") int comentarios,
            @Value("${app.limites.adjuntos-por-ip:10}") int adjuntos,
            @Value("${app.limites.login-por-ip:20}") int login,
            @Value("${app.limites.recuperacion-por-ip:5}") int recuperacion,
            @Value("${app.limites.ventana-minutos:10}") long ventanaMinutos
    ) {
        this(tickets, comentarios, adjuntos, login, recuperacion, Duration.ofMinutes(ventanaMinutos), Clock.systemUTC());
    }

    LimitePeticionesFilter(int tickets, int comentarios, int adjuntos, Duration ventana, Clock reloj) {
        this(tickets, comentarios, adjuntos, 20, 5, ventana, reloj);
    }

    LimitePeticionesFilter(int tickets, int comentarios, int adjuntos, int login, int recuperacion,
                           Duration ventana, Clock reloj) {
        this.reglas = List.of(
                new Regla("crear-ticket", "POST", Pattern.compile("^/api/tickets/?$"), tickets),
                new Regla("comentario-publico", "POST", Pattern.compile("^/api/tickets/seguimiento/[^/]+/comentarios/?$"), comentarios),
                new Regla("adjunto-publico", "POST", Pattern.compile("^/api/tickets/seguimiento/[^/]+/adjuntos/?$"), adjuntos),
                // Quien prueba contraseñas de MUCHAS cuentas desde una IP (el bloqueo por cuenta no lo frena).
                new Regla("login", "POST", Pattern.compile("^/api/auth/login/?$"), login),
                // Cada pedido envía un correo: sin límite serviría para llenar de correos a alguien.
                new Regla("olvide-clave", "POST", Pattern.compile("^/api/auth/olvide-clave/?$"), recuperacion),
                new Regla("restablecer-clave", "POST", Pattern.compile("^/api/auth/restablecer-clave/?$"), recuperacion * 2)
        );
        this.ventanaMs = ventana.toMillis();
        this.reloj = reloj;
    }

    @Override
    protected void doFilterInternal(
            @NonNull HttpServletRequest request,
            @NonNull HttpServletResponse response,
            @NonNull FilterChain filterChain
    ) throws ServletException, IOException {

        Regla regla = reglaPara(request);
        if (regla != null) {
            long ahora = reloj.millis();
            Ventana ventana = ventanas.compute(regla.nombre() + "|" + request.getRemoteAddr(), (clave, actual) ->
                    actual == null || ahora - actual.inicioMs() >= ventanaMs
                            ? new Ventana(ahora, 1)
                            : new Ventana(actual.inicioMs(), actual.cuenta() + 1));

            if (ventana.cuenta() > regla.maximo()) {
                long segundosRestantes = Math.max(1, (ventana.inicioMs() + ventanaMs - ahora + 999) / 1000);
                responderDemasiadasPeticiones(request, response, segundosRestantes);
                return;
            }
        }

        filterChain.doFilter(request, response);
    }

    private Regla reglaPara(HttpServletRequest request) {
        String ruta = request.getRequestURI().substring(request.getContextPath().length());
        for (Regla regla : reglas) {
            if (regla.metodo().equalsIgnoreCase(request.getMethod()) && regla.ruta().matcher(ruta).matches()) {
                return regla;
            }
        }
        return null;
    }

    private void responderDemasiadasPeticiones(HttpServletRequest request, HttpServletResponse response,
                                               long segundosRestantes) throws IOException {
        response.setHeader("Retry-After", String.valueOf(segundosRestantes));
        RespuestaError.escribir(request, response, HttpStatus.TOO_MANY_REQUESTS,
                "Hiciste demasiadas solicitudes seguidas. Espera unos minutos e intenta de nuevo.");
    }

    /** Borra los contadores de ventanas ya terminadas para que el mapa no crezca sin fin. */
    @Scheduled(fixedDelay = 10, timeUnit = TimeUnit.MINUTES)
    void limpiarVentanasVencidas() {
        long ahora = reloj.millis();
        ventanas.values().removeIf(v -> ahora - v.inicioMs() >= ventanaMs);
    }
}
