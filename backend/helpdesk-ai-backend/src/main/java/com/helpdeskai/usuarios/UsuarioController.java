package com.helpdeskai.usuarios;

import com.helpdeskai.usuarios.dto.CambiarEstadoUsuarioRequest;
import com.helpdeskai.usuarios.dto.CrearUsuarioRequest;
import com.helpdeskai.usuarios.dto.EditarUsuarioRequest;
import com.helpdeskai.usuarios.dto.FijarClaveRequest;
import com.helpdeskai.usuarios.dto.UsuarioResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/usuarios")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class UsuarioController {

    private final UsuarioRepository usuarioRepository;
    private final UsuarioService usuarioService;

    // Inventario completo del equipo: administradores y técnicos, activos e inactivos.
    @GetMapping
    public List<UsuarioResponse> listarTodos() {
        return usuarioService.listarTodos();
    }

    // Usado por el selector de "Asignar técnico": solo técnicos activos.
    @GetMapping("/tecnicos")
    public List<UsuarioResponse> listarTecnicos() {
        return usuarioRepository.findByRolAndActivoTrue(RolUsuario.TECNICO).stream()
                .map(UsuarioResponse::desde)
                .toList();
    }

    @PostMapping
    public ResponseEntity<UsuarioResponse> crear(@Valid @RequestBody CrearUsuarioRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(usuarioService.crear(request));
    }

    // Nombre, correo y rol. 409 si el correo ya es de otra cuenta; 422 si dejaría el sistema sin administradores.
    @PutMapping("/{id}")
    public UsuarioResponse editar(@PathVariable Long id, @Valid @RequestBody EditarUsuarioRequest request,
                                  Authentication authentication) {
        return usuarioService.editar(id, request, authentication.getName());
    }

    // Desactivar = "eliminar" un técnico sin romper el historial de tickets que ya atendió.
    // Reactivar usa el mismo endpoint con activo=true.
    @PutMapping("/{id}/estado")
    public UsuarioResponse cambiarEstado(@PathVariable Long id, @Valid @RequestBody CambiarEstadoUsuarioRequest request,
                                         Authentication authentication) {
        return usuarioService.cambiarEstado(id, request.getActivo(), authentication.getName());
    }

    // Contraseña nueva para otra cuenta: también la desbloquea y cierra sus sesiones abiertas.
    @PutMapping("/{id}/clave")
    public ResponseEntity<Void> fijarClave(@PathVariable Long id, @Valid @RequestBody FijarClaveRequest request,
                                           Authentication authentication) {
        usuarioService.fijarClave(id, request, authentication.getName());
        return ResponseEntity.noContent().build();
    }
}
