package com.helpdeskai.auth;

import com.helpdeskai.common.CampoInvalidoException;
import com.helpdeskai.usuarios.Usuario;
import com.helpdeskai.usuarios.UsuarioRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.OffsetDateTime;
import java.util.Base64;
import java.util.HexFormat;

/**
 * "¿Olvidaste tu contraseña?": un enlace de un solo uso que vence en pocos minutos.
 *
 *  - La respuesta es la misma exista o no el correo: la API no revela qué cuentas existen.
 *  - El token tiene 256 bits aleatorios y en la base solo se guarda su hash SHA-256.
 *  - Pedir un enlace nuevo anula los anteriores; usarlo cierra todas las sesiones de la cuenta
 *    y la desbloquea.
 */
@Service
public class RecuperacionClaveService {

    private static final SecureRandom ALEATORIO = new SecureRandom();

    private final UsuarioRepository usuarioRepository;
    private final TokenRecuperacionRepository tokenRepository;
    private final SesionService sesionService;
    private final PasswordEncoder passwordEncoder;
    private final ApplicationEventPublisher eventos;
    private final String frontendUrl;
    private final long minutosVigencia;

    public RecuperacionClaveService(UsuarioRepository usuarioRepository,
                                    TokenRecuperacionRepository tokenRepository,
                                    SesionService sesionService,
                                    PasswordEncoder passwordEncoder,
                                    ApplicationEventPublisher eventos,
                                    @Value("${app.mail.frontend-url}") String frontendUrl,
                                    @Value("${app.cuentas.minutos-recuperacion:30}") long minutosVigencia) {
        this.usuarioRepository = usuarioRepository;
        this.tokenRepository = tokenRepository;
        this.sesionService = sesionService;
        this.passwordEncoder = passwordEncoder;
        this.eventos = eventos;
        this.frontendUrl = frontendUrl.endsWith("/") ? frontendUrl.substring(0, frontendUrl.length() - 1) : frontendUrl;
        this.minutosVigencia = minutosVigencia;
    }

    @Transactional
    public void solicitar(String email) {
        usuarioRepository.findByEmail(email.trim()).filter(Usuario::isActivo).ifPresent(usuario -> {
            OffsetDateTime ahora = OffsetDateTime.now();
            tokenRepository.anularPendientesDe(usuario.getId(), ahora);

            String token = generarToken();
            tokenRepository.save(TokenRecuperacion.builder()
                    .usuario(usuario)
                    .tokenHash(hash(token))
                    .fechaCreacion(ahora)
                    .fechaExpiracion(ahora.plusMinutes(minutosVigencia))
                    .build());

            eventos.publishEvent(new RecuperacionClaveSolicitadaEvent(
                    usuario.getEmail(), usuario.getNombre(),
                    frontendUrl + "/restablecer-clave?token=" + token, minutosVigencia));
        });
    }

    @Transactional
    public void restablecer(String token, String claveNueva) {
        OffsetDateTime ahora = OffsetDateTime.now();
        TokenRecuperacion recuperacion = tokenRepository.findByTokenHash(hash(token.trim()))
                .filter(t -> t.esUsable(ahora) && t.getUsuario().isActivo())
                .orElseThrow(() -> new CampoInvalidoException("token",
                        "El enlace para restablecer la contraseña no es válido o ya venció. Solicita uno nuevo."));

        Usuario usuario = recuperacion.getUsuario();
        usuario.setPasswordHash(passwordEncoder.encode(claveNueva));
        usuario.setIntentosFallidos(0);
        usuario.setBloqueadoHasta(null);
        recuperacion.setFechaUso(ahora);
        sesionService.revocarTodas(usuario.getId());
    }

    /** Todas las madrugadas: borra los enlaces vencidos hace más de un día. */
    @Scheduled(cron = "${app.cuentas.cron-limpieza:0 30 3 * * *}")
    public void limpiarEnlacesVencidos() {
        tokenRepository.borrarAntiguos(OffsetDateTime.now().minusDays(1));
    }

    private static String generarToken() {
        byte[] bytes = new byte[32];
        ALEATORIO.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    static String hash(String token) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 no disponible", e);
        }
    }
}
