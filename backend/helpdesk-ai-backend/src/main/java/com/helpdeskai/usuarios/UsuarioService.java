package com.helpdeskai.usuarios;

import com.helpdeskai.common.RecursoDuplicadoException;
import com.helpdeskai.common.ResourceNotFoundException;
import com.helpdeskai.tickets.EstadoTicket;
import com.helpdeskai.tickets.TicketRepository;
import com.helpdeskai.usuarios.dto.CrearUsuarioRequest;
import com.helpdeskai.usuarios.dto.UsuarioResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class UsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final TicketRepository ticketRepository;
    private final PasswordEncoder passwordEncoder;

    /** Datos del usuario que inició sesión (pantalla "Mi cuenta"). */
    @Transactional(readOnly = true)
    public UsuarioResponse perfil(String email) {
        Usuario usuario = usuarioRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario no encontrado"));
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
        if (usuarioRepository.existsByEmail(request.getEmail())) {
            throw new RecursoDuplicadoException("email", "Ya existe un usuario registrado con ese correo.");
        }

        Usuario usuario = Usuario.builder()
                .nombre(request.getNombre())
                .email(request.getEmail())
                .passwordHash(passwordEncoder.encode(request.getPassword()))
                .rol(request.getRol())
                .activo(true)
                .build();

        return UsuarioResponse.desde(usuarioRepository.save(usuario));
    }

    @Transactional
    public UsuarioResponse cambiarEstado(Long id, boolean activo) {
        Usuario usuario = usuarioRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario no encontrado"));
        usuario.setActivo(activo);
        return UsuarioResponse.desde(usuarioRepository.save(usuario), contarTicketsActivos(usuario));
    }

    private long contarTicketsActivos(Usuario u) {
        return ticketRepository.contarActivosDeTecnico(u.getId(), List.of(EstadoTicket.RESUELTO, EstadoTicket.CERRADO));
    }
}
