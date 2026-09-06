package com.helpdeskai.adjuntos;

import com.helpdeskai.adjuntos.dto.AdjuntoResponse;
import com.helpdeskai.common.BusinessException;
import com.helpdeskai.common.ResourceNotFoundException;
import com.helpdeskai.tickets.Ticket;
import com.helpdeskai.tickets.TicketRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AdjuntoService {

    private static final Set<String> TIPOS_PERMITIDOS = Set.of(
            "image/jpeg", "image/png", "image/webp", "image/gif", "application/pdf"
    );

    private final AdjuntoRepository adjuntoRepository;
    private final TicketRepository ticketRepository;
    private final SupabaseStorageService storageService;
    private final SimpMessagingTemplate messagingTemplate;

    @Transactional(readOnly = true)
    public List<AdjuntoResponse> listarPorTicket(Long ticketId) {
        return adjuntoRepository.findByTicketId(ticketId).stream()
                .map(AdjuntoResponse::desde)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<AdjuntoResponse> listarPorCodigo(UUID codigo) {
        Ticket ticket = buscarPorCodigo(codigo);
        return listarPorTicket(ticket.getId());
    }

    @Transactional
    public AdjuntoResponse subir(Long ticketId, MultipartFile archivo) {
        Ticket ticket = ticketRepository.findById(ticketId)
                .orElseThrow(() -> new ResourceNotFoundException("Ticket no encontrado"));
        return subirParaTicket(ticket, archivo);
    }

    @Transactional
    public AdjuntoResponse subirPorCodigo(UUID codigo, MultipartFile archivo) {
        Ticket ticket = buscarPorCodigo(codigo);
        return subirParaTicket(ticket, archivo);
    }

    private AdjuntoResponse subirParaTicket(Ticket ticket, MultipartFile archivo) {
        if (archivo == null || archivo.isEmpty()) {
            throw new BusinessException("Debe adjuntar un archivo");
        }
        String tipo = archivo.getContentType();
        if (tipo == null || !TIPOS_PERMITIDOS.contains(tipo)) {
            throw new BusinessException("Solo se permiten imágenes (JPG, PNG, WEBP, GIF) o archivos PDF");
        }

        String nombreOriginal = archivo.getOriginalFilename() != null ? archivo.getOriginalFilename() : "archivo";
        String nombreSanitizado = nombreOriginal.replaceAll("[^a-zA-Z0-9._-]", "_");
        String path = "tickets/" + ticket.getId() + "/" + UUID.randomUUID() + "-" + nombreSanitizado;

        String url;
        try {
            url = storageService.subir(path, archivo.getBytes(), tipo);
        } catch (java.io.IOException e) {
            throw new BusinessException("No se pudo leer el archivo enviado");
        }

        Adjunto adjunto = Adjunto.builder()
                .ticket(ticket)
                .urlStorage(url)
                .nombreArchivo(nombreOriginal)
                .build();

        AdjuntoResponse response = AdjuntoResponse.desde(adjuntoRepository.save(adjunto));

        // Igual que con los comentarios: se transmite en vivo para que el otro
        // lado (técnico o solicitante) vea el archivo aparecer sin recargar.
        messagingTemplate.convertAndSend("/topic/tickets/" + ticket.getId() + "/adjuntos", response);

        return response;
    }

    private Ticket buscarPorCodigo(UUID codigo) {
        return ticketRepository.findByCodigoSeguimiento(codigo)
                .orElseThrow(() -> new ResourceNotFoundException("Código de seguimiento no válido"));
    }
}
