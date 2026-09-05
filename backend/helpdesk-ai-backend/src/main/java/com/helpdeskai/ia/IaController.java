package com.helpdeskai.ia;

import com.helpdeskai.common.ResourceNotFoundException;
import com.helpdeskai.ia.dto.AnalisisIaResponse;
import com.helpdeskai.ia.dto.FeedbackRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/tickets/{ticketId}")
@RequiredArgsConstructor
public class IaController {

    private final IaAnalysisService iaAnalysisService;
    private final AnalisisIARepository analisisIARepository;

    @GetMapping("/analisis-ia")
    public AnalisisIaResponse obtener(@PathVariable Long ticketId) {
        AnalisisIA analisis = analisisIARepository.findByTicketId(ticketId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Este ticket todavía no tiene análisis de IA (puede seguir en proceso o haber fallado)"));
        return AnalisisIaResponse.desde(analisis);
    }

    // Re-dispara el análisis manualmente (ej. si falló la primera vez, o cambió la descripción).
    @PostMapping("/analizar-ia")
    public ResponseEntity<AnalisisIaResponse> reanalizar(@PathVariable Long ticketId) {
        AnalisisIA analisis = iaAnalysisService.analizar(ticketId);
        return ResponseEntity.ok(AnalisisIaResponse.desde(analisis));
    }

    @PutMapping("/analisis-ia/feedback")
    public AnalisisIaResponse feedback(@PathVariable Long ticketId, @Valid @RequestBody FeedbackRequest request) {
        AnalisisIA analisis = analisisIARepository.findByTicketId(ticketId)
                .orElseThrow(() -> new ResourceNotFoundException("Este ticket no tiene análisis de IA"));
        analisis.setFeedbackTecnico(request.getFeedback());
        analisisIARepository.save(analisis);
        return AnalisisIaResponse.desde(analisis);
    }
}
