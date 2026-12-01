package com.helpdeskai.config;

import com.helpdeskai.usuarios.RolUsuario;
import com.helpdeskai.usuarios.Usuario;
import com.helpdeskai.usuarios.UsuarioRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.regex.Pattern;

/**
 * Primer administrador de una instalación nueva (Docker o servidor), sin tocar SQL a mano.
 *
 * Con ADMIN_EMAIL y ADMIN_PASSWORD definidos, al arrancar:
 *  - si no existe una cuenta con ese correo, la crea como ADMIN activa;
 *  - si existe pero es la cuenta semilla del esquema (sin contraseña real), le asigna esa clave;
 *  - si ya tiene una contraseña real, no la toca (nunca se pisa una clave que alguien eligió).
 * Las cuentas semilla sin contraseña que queden se desactivan: no sirven para entrar y no deben
 * contar como administradores activos.
 */
@Slf4j
@Component
public class AdministradorInicial implements ApplicationRunner {

    /** El hash de relleno de V1__esquema_inicial.sql: no es un BCrypt válido. */
    static final String HASH_SEMILLA = "$2a$10$CAMBIAR";
    private static final Pattern CLAVE_SEGURA = Pattern.compile("^(?=.*[A-Za-z])(?=.*\\d).{8,72}$");

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final String nombre;
    private final String email;
    private final String password;

    public AdministradorInicial(UsuarioRepository usuarioRepository,
                                PasswordEncoder passwordEncoder,
                                @Value("${app.admin-inicial.nombre:Administrador}") String nombre,
                                @Value("${app.admin-inicial.email:}") String email,
                                @Value("${app.admin-inicial.password:}") String password) {
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
        this.nombre = nombre;
        this.email = email == null ? "" : email.trim();
        this.password = password == null ? "" : password;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (email.isBlank() || password.isBlank()) {
            return;
        }
        if (!CLAVE_SEGURA.matcher(password).matches()) {
            throw new IllegalStateException(
                    "ADMIN_PASSWORD debe tener entre 8 y 72 caracteres, con al menos una letra y un número.");
        }

        usuarioRepository.findByEmail(email).ifPresentOrElse(existente -> {
            if (esSemilla(existente)) {
                existente.setPasswordHash(passwordEncoder.encode(password));
                existente.setActivo(true);
                existente.setRol(RolUsuario.ADMIN);
                log.info("Administrador inicial {}: se le asignó la contraseña de ADMIN_PASSWORD.", email);
            } else {
                log.info("El administrador {} ya tiene contraseña: ADMIN_PASSWORD se ignora (puedes quitarla del .env).", email);
            }
        }, () -> {
            usuarioRepository.save(Usuario.builder()
                    .nombre(nombre.isBlank() ? "Administrador" : nombre.trim())
                    .email(email)
                    .passwordHash(passwordEncoder.encode(password))
                    .rol(RolUsuario.ADMIN)
                    .activo(true)
                    .build());
            log.info("Administrador inicial {} creado.", email);
        });

        usuarioRepository.findAll().stream()
                .filter(u -> u.isActivo() && esSemilla(u) && !u.getEmail().equals(email))
                .forEach(u -> {
                    u.setActivo(false);
                    log.info("Cuenta semilla {} desactivada: no tiene contraseña.", u.getEmail());
                });
    }

    private static boolean esSemilla(Usuario usuario) {
        return usuario.getPasswordHash() != null && usuario.getPasswordHash().startsWith(HASH_SEMILLA);
    }
}
