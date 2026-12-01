package com.helpdeskai.auth;

import com.helpdeskai.auth.dto.LoginResponse;
import com.helpdeskai.common.DemasiadosIntentosException;
import com.helpdeskai.security.CustomUserDetailsService;
import com.helpdeskai.security.JwtService;
import com.helpdeskai.usuarios.Usuario;
import com.helpdeskai.usuarios.UsuarioRepository;
import io.jsonwebtoken.JwtException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * Inicio de sesión, renovación del access token, salida y revocación de sesiones.
 *
 * Bloqueo por intentos: tras {@code app.cuentas.intentos-maximos} contraseñas incorrectas seguidas
 * la cuenta queda bloqueada {@code app.cuentas.minutos-bloqueo} minutos (429). Mientras dure, Spring
 * rechaza el login antes de comparar la contraseña: no se puede seguir probando claves. El límite por
 * IP de LimitePeticionesFilter complementa esto contra quien prueba muchas cuentas distintas.
 */
@Service
public class SesionService {

    private static final Logger log = LoggerFactory.getLogger(SesionService.class);
    private static final String MENSAJE_BLOQUEO =
            "Demasiados intentos fallidos. Por seguridad, la cuenta quedó bloqueada por %d minutos. "
                    + "Espera o restablece tu contraseña con \"¿Olvidaste tu contraseña?\".";

    private final AuthenticationManager authenticationManager;
    private final CustomUserDetailsService userDetailsService;
    private final JwtService jwtService;
    private final UsuarioRepository usuarioRepository;
    private final SesionRepository sesionRepository;
    private final int intentosMaximos;
    private final Duration duracionBloqueo;
    private final Duration duracionSesion;

    public SesionService(AuthenticationManager authenticationManager,
                         CustomUserDetailsService userDetailsService,
                         JwtService jwtService,
                         UsuarioRepository usuarioRepository,
                         SesionRepository sesionRepository,
                         @Value("${app.cuentas.intentos-maximos:5}") int intentosMaximos,
                         @Value("${app.cuentas.minutos-bloqueo:15}") long minutosBloqueo,
                         @Value("${app.jwt.refresh-expiration-ms}") long refreshExpirationMs) {
        this.authenticationManager = authenticationManager;
        this.userDetailsService = userDetailsService;
        this.jwtService = jwtService;
        this.usuarioRepository = usuarioRepository;
        this.sesionRepository = sesionRepository;
        this.intentosMaximos = intentosMaximos;
        this.duracionBloqueo = Duration.ofMinutes(minutosBloqueo);
        this.duracionSesion = Duration.ofMillis(refreshExpirationMs);
    }

    /**
     * Sin @Transactional a propósito: cada paso (sumar un intento, bloquear, crear la sesión) se
     * guarda por su cuenta. Un login fallido termina en excepción y no debe deshacer el contador.
     */
    public LoginResponse iniciarSesion(String email, String password) {
        UserDetails detalles;
        try {
            // UserDetailsService (usuarios de la BD) + BCrypt. Revisa también cuenta activa y bloqueo.
            detalles = (UserDetails) authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(email, password)).getPrincipal();
        } catch (LockedException e) {
            throw bloqueada(email);
        } catch (BadCredentialsException e) {
            if (registrarFallo(email)) {
                log.warn("Cuenta {} bloqueada por {} intentos fallidos de inicio de sesión", email, intentosMaximos);
                throw bloqueada(email);
            }
            throw new BadCredentialsException("Credenciales inválidas");
        } catch (AuthenticationException e) {
            // Cuenta desactivada u otro motivo: el mismo mensaje, para no dar pistas.
            throw new BadCredentialsException("Credenciales inválidas");
        }

        Usuario usuario = usuarioRepository.findByEmail(detalles.getUsername()).orElseThrow();
        if (usuario.getIntentosFallidos() > 0 || usuario.getBloqueadoHasta() != null) {
            usuarioRepository.reiniciarIntentos(usuario.getId());
        }
        UUID sesion = crearSesion(usuario);
        return respuesta(detalles, sesion, jwtService.generarRefreshToken(detalles, sesion));
    }

    /** Access token nuevo para una sesión que sigue activa. El refresh token se reutiliza hasta que vence. */
    @Transactional(readOnly = true)
    public LoginResponse renovar(String refreshToken) {
        JwtService.TokenLeido token;
        try {
            token = jwtService.leerRefreshToken(refreshToken);
        } catch (JwtException | IllegalArgumentException e) {
            throw sesionExpirada();
        }
        if (token.sesion() == null) {
            throw sesionExpirada();
        }
        OffsetDateTime ahora = OffsetDateTime.now();
        Sesion sesion = sesionRepository.findById(token.sesion())
                .filter(s -> s.estaActiva(ahora))
                .orElseThrow(this::sesionExpirada);
        Usuario usuario = sesion.getUsuario();
        if (!usuario.isActivo() || !usuario.getEmail().equals(token.email())) {
            throw sesionExpirada();
        }
        UserDetails detalles = userDetailsService.loadUserByUsername(usuario.getEmail());
        return respuesta(detalles, sesion.getId(), refreshToken);
    }

    /** "Salir": revoca la sesión del refresh token. Si el token no es válido no hay nada que revocar. */
    public void cerrarSesion(String refreshToken) {
        try {
            JwtService.TokenLeido token = jwtService.leerRefreshToken(refreshToken);
            if (token.sesion() != null) {
                sesionRepository.revocar(token.sesion(), OffsetDateTime.now());
            }
        } catch (JwtException | IllegalArgumentException e) {
            // Token vencido o inválido: esa sesión ya no sirve de todas formas.
        }
    }

    /** Cierra todas las sesiones de un usuario (contraseña cambiada por el admin, desactivado, rol cambiado...). */
    public void revocarTodas(Long usuarioId) {
        sesionRepository.revocarTodasDe(usuarioId, OffsetDateTime.now());
    }

    /** Cierra las demás sesiones de un usuario y conserva la actual (cambió su propia contraseña). */
    public void revocarOtras(Long usuarioId, UUID sesionActual) {
        if (sesionActual == null) {
            revocarTodas(usuarioId);
        } else {
            sesionRepository.revocarOtrasDe(usuarioId, sesionActual, OffsetDateTime.now());
        }
    }

    /** Todas las madrugadas: borra sesiones que vencieron o se revocaron hace más de 30 días. */
    @Scheduled(cron = "${app.cuentas.cron-limpieza:0 30 3 * * *}")
    public void limpiarSesionesAntiguas() {
        int borradas = sesionRepository.borrarAntiguas(OffsetDateTime.now().minusDays(30));
        if (borradas > 0) {
            log.info("Limpieza: {} sesiones antiguas borradas", borradas);
        }
    }

    // ---------- Privados ----------

    private UUID crearSesion(Usuario usuario) {
        OffsetDateTime ahora = OffsetDateTime.now();
        Sesion sesion = Sesion.builder()
                .id(UUID.randomUUID())
                .usuario(usuario)
                .fechaCreacion(ahora)
                .fechaExpiracion(ahora.plus(duracionSesion))
                .build();
        return sesionRepository.save(sesion).getId();
    }

    /** Suma un intento fallido. Devuelve true si con este la cuenta quedó bloqueada. */
    private boolean registrarFallo(String email) {
        if (usuarioRepository.sumarIntentoFallido(email) == 0) {
            return false; // el correo no existe: nada que contar
        }
        return usuarioRepository.bloquearSiSuperaIntentos(email, intentosMaximos, OffsetDateTime.now().plus(duracionBloqueo)) > 0;
    }

    private DemasiadosIntentosException bloqueada(String email) {
        long segundos = usuarioRepository.findByEmail(email)
                .map(Usuario::getBloqueadoHasta)
                .map(hasta -> Duration.between(OffsetDateTime.now(), hasta).toSeconds())
                .orElse(duracionBloqueo.toSeconds());
        return new DemasiadosIntentosException(MENSAJE_BLOQUEO.formatted(duracionBloqueo.toMinutes()), segundos);
    }

    private BadCredentialsException sesionExpirada() {
        return new BadCredentialsException("Sesión expirada. Inicia sesión nuevamente.");
    }

    private LoginResponse respuesta(UserDetails usuario, UUID sesion, String refreshToken) {
        String rol = usuario.getAuthorities().iterator().next().getAuthority().replace("ROLE_", "");
        return new LoginResponse(
                jwtService.generarToken(usuario, sesion),
                "Bearer",
                jwtService.getExpiracionSegundos(),
                refreshToken,
                usuario.getUsername(),
                rol
        );
    }
}
