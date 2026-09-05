package com.helpdeskai.usuarios;

import com.helpdeskai.usuarios.dto.UsuarioResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/usuarios")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class UsuarioController {

    private final UsuarioRepository usuarioRepository;

    @GetMapping("/tecnicos")
    public List<UsuarioResponse> listarTecnicos() {
        return usuarioRepository.findByRolAndActivoTrue(RolUsuario.TECNICO).stream()
                .map(UsuarioResponse::desde)
                .toList();
    }
}
