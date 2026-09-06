package com.helpdeskai.comentarios;

import com.helpdeskai.comentarios.dto.ComentarioResponse;
import com.helpdeskai.comentarios.dto.CrearComentarioRequest;
import com.helpdeskai.usuarios.Usuario;
import com.helpdeskai.usuarios.UsuarioRepository;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/tickets")
@RequiredArgsConstructor
public class ComentarioController {

    private final ChatService chatService;
    private final UsuarioRepository usuarioRepository;

    // ---------- Público: chat del solicitante, vía código de seguimiento ----------

    @GetMapping("/seguimiento/{codigo}/comentarios")
    public List<ComentarioResponse> listarPublico(@PathVariable UUID codigo) {
        return chatService.listarPorCodigo(codigo);
    }

    @PostMapping("/seguimiento/{codigo}/comentarios")
    public ResponseEntity<ComentarioResponse> comentarPublico(
            @PathVariable UUID codigo, @Valid @RequestBody CrearComentarioRequest request
    ) {
        ComentarioResponse guardado = chatService.agregarComentarioSolicitante(codigo, request.getMensaje());
        return ResponseEntity.status(HttpStatus.CREATED).body(guardado);
    }

    // ---------- Staff: chat desde la bandeja/detalle (requiere JWT) ----------

    @GetMapping("/{id}/comentarios")
    public List<ComentarioResponse> listar(@PathVariable Long id) {
        return chatService.listarPorTicket(id);
    }

    @PostMapping("/{id}/comentarios")
    public ResponseEntity<ComentarioResponse> comentar(
            @PathVariable Long id, @Valid @RequestBody CrearComentarioRequest request, Authentication authentication
    ) {
        Usuario autor = usuarioRepository.findByEmail(authentication.getName()).orElseThrow();
        ComentarioResponse guardado = chatService.agregarComentarioTecnico(id, request.getMensaje(), autor);
        return ResponseEntity.status(HttpStatus.CREATED).body(guardado);
    }
}
