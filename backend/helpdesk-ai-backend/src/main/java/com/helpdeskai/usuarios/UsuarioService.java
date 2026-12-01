package com.helpdeskai.usuarios;

import com.helpdeskai.auth.SesionService;
import com.helpdeskai.common.BusinessException;
import com.helpdeskai.common.CampoInvalidoException;
import com.helpdeskai.common.RecursoDuplicadoException;
import com.helpdeskai.common.ResourceNotFoundException;
import com.helpdeskai.tickets.EstadoTicket;
import com.helpdeskai.tickets.TicketRepository;
import com.helpdeskai.usuarios.dto.CambiarClaveRequest;
import com.helpdeskai.usuarios.dto.CrearUsuarioRequest;
import com.helpdeskai.usuarios.dto.EditarUsuarioRequest;
import com.helpdeskai.usuarios.dto.FijarClaveRequest;
import com.helpdeskai.usuarios.dto.UsuarioResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

/**
 * Cuentas del personal. Reglas para no dejar el sistema sin administración:
 *  - nadie puede desactivarse ni quitarse el rol de ADMIN a sí mismo;
 *  - siempre queda al menos un administrador activo.
 * Cuando cambia algo que afecta el acceso (contraseña, correo, rol, desactivación) se cierran las
 * sesiones abiertas de esa cuenta: sus tokens dejan de servir en ese momento.
 */
@Service
@RequiredArgsConstructor
public class UsuarioService {

    private static final String CORREO_REPETIDO = "Ya existe un usuario registrado con ese correo.";

    private final UsuarioRepository usuarioRepository;
    private final TicketRepository ticketRepository;
    private final PasswordEncoder passwordEncoder;
    private final SesionService sesionService;

    /** Datos del usuario que inició sesión (pantalla "Mi cuenta"). */
    @Transactional(readOnly = true)
    public UsuarioResponse perfil(String email) {
        Usuario usuario = porEmail(email);
        return UsuarioResponse.desde(usuario, contarTicketsActivos(usuario));
    }

    @Transactional(readOnly = true)
    public List<UsuarioResponse> listarTodos() {
        return usuarioRepository.findAll().stream()
                .map(u -> UsuarioResponse.desde(u, contarTicketsActivos(u)))
                .toList();
    }

    @Transactional
    public UsuarioResponse crear(CrearUsuarioRequest request) {
        String email = request.getEmail().trim();
        if (usuarioRepository.existsByEmail(email)) {
            throw new RecursoDuplicadoException("email", CORREO_REPETIDO);
        }

        Usuario usuario = Usuario.builder()
                .nombre(request.getNombre().trim())
                .email(email)
                .passwordHash(passwordEncoder.encode(request.getPassword()))
                .rol(request.getRol())
                .activo(true)
                .build();

        return UsuarioResponse.desde(usuarioRepository.save(usuario));
    }

    @Transactional
    public UsuarioResponse editar(Long id, EditarUsuarioRequest request, String emailActor) {
        Usuario usuario = porId(id);
        String email = request.getEmail().trim();
        if (usuarioRepository.existsByEmailAndIdNot(email, id)) {
            throw new RecursoDuplicadoException("email", CORREO_REPETIDO);
        }
        if (usuario.getRol() == RolUsuario.ADMIN && request.getRol() != RolUsuario.ADMIN) {
            if (usuario.getEmail().equals(emailActor)) {
                throw new BusinessException("No puedes quitarte a ti mismo el rol de administrador.");
            }
            exigirOtroAdminActivo(usuario);
        }

        boolean cambiaAcceso = !usuario.getEmail().equals(email) || usuario.getRol() != request.getRol();
        usuario.setNombre(request.getNombre().trim());
        usuario.setEmail(email);
        usuario.setRol(request.getRol());
        if (cambiaAcceso) {
            // El token lleva el correo y el rol: con datos nuevos hay que volver a iniciar sesión.
            sesionService.revocarTodas(usuario.getId());
        }
        return UsuarioResponse.desde(usuario, contarTicketsActivos(usuario));
    }

    @Transactional
    public UsuarioResponse cambiarEstado(Long id, boolean activo, String emailActor) {
        Usuario usuario = porId(id);
        if (!activo && usuario.isActivo()) {
            if (usuario.getEmail().equals(emailActor)) {
                throw new BusinessException("No puedes desactivar tu propia cuenta.");
            }
            if (usuario.getRol() == RolUsuario.ADMIN) {
                exigirOtroAdminActivo(usuario);
            }
            sesionService.revocarTodas(usuario.getId());
        }
        usuario.setActivo(activo);
        return UsuarioResponse.desde(usuario, contarTicketsActivos(usuario));
    }

    /** El administrador le pone una contraseña nueva a otra cuenta (p. ej. si el técnico no tiene correo). */
    @Transactional
    public void fijarClave(Long id, FijarClaveRequest request, String emailActor) {
        Usuario usuario = porId(id);
        if (usuario.getEmail().equals(emailActor)) {
            throw new BusinessException("Para cambiar tu propia contraseña usa \"Mi cuenta\".");
        }
        usuario.setPasswordHash(passwordEncoder.encode(request.getClaveNueva()));
        usuario.setIntentosFallidos(0);
        usuario.setBloqueadoHasta(null);
        sesionService.revocarTodas(usuario.getId());
    }

    /** El usuario cambia su propia contraseña: se cierran sus OTRAS sesiones y la actual sigue abierta. */
    @Transactional
    public void cambiarMiClave(String email, UUID sesionActual, CambiarClaveRequest request) {
        Usuario usuario = porEmail(email);
        if (!passwordEncoder.matches(request.getClaveActual(), usuario.getPasswordHash())) {
            throw new CampoInvalidoException("claveActual", "La contraseña actual no es correcta.");
        }
        usuario.setPasswordHash(passwordEncoder.encode(request.getClaveNueva()));
        sesionService.revocarOtras(usuario.getId(), sesionActual);
    }

    private void exigirOtroAdminActivo(Usuario usuario) {
        if (usuario.isActivo() && usuarioRepository.countByRolAndActivoTrue(RolUsuario.ADMIN) <= 1) {
            throw new BusinessException("Debe quedar al menos un administrador activo.");
        }
    }

    private Usuario porId(Long id) {
        return usuarioRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario no encontrado"));
    }

    private Usuario porEmail(String email) {
        return usuarioRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario no encontrado"));
    }

    private long contarTicketsActivos(Usuario u) {
        return ticketRepository.contarActivosDeTecnico(u.getId(), List.of(EstadoTicket.RESUELTO, EstadoTicket.CERRADO));
    }
}
