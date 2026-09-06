package com.helpdeskai.adjuntos;

import com.helpdeskai.adjuntos.dto.AdjuntoResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/tickets")
@RequiredArgsConstructor
public class AdjuntoController {

    private final AdjuntoService adjuntoService;

    // ---------- Público: el solicitante adjunta archivos vía código de seguimiento ----------

    @GetMapping("/seguimiento/{codigo}/adjuntos")
    public List<AdjuntoResponse> listarPublico(@PathVariable UUID codigo) {
        return adjuntoService.listarPorCodigo(codigo);
    }

    @PostMapping("/seguimiento/{codigo}/adjuntos")
    public ResponseEntity<AdjuntoResponse> subirPublico(@PathVariable UUID codigo, @RequestParam("archivo") MultipartFile archivo) {
        return ResponseEntity.status(HttpStatus.CREATED).body(adjuntoService.subirPorCodigo(codigo, archivo));
    }

    // ---------- Staff (requiere JWT) ----------

    @GetMapping("/{id}/adjuntos")
    public List<AdjuntoResponse> listar(@PathVariable Long id) {
        return adjuntoService.listarPorTicket(id);
    }

    @PostMapping("/{id}/adjuntos")
    public ResponseEntity<AdjuntoResponse> subir(@PathVariable Long id, @RequestParam("archivo") MultipartFile archivo) {
        return ResponseEntity.status(HttpStatus.CREATED).body(adjuntoService.subir(id, archivo));
    }
}
