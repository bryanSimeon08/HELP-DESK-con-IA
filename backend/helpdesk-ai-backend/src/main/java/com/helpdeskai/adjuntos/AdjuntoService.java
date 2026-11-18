package com.helpdeskai.adjuntos;

import com.helpdeskai.adjuntos.dto.AdjuntoResponse;
import com.helpdeskai.common.BusinessException;
import com.helpdeskai.common.ResourceNotFoundException;
import com.helpdeskai.config.CanalesTicket;
import com.helpdeskai.tickets.Ticket;
import com.helpdeskai.tickets.TicketRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AdjuntoService {

    private static final int LARGO_MAXIMO_NOMBRE = 150; // columna adjuntos.nombre_archivo

    private final AdjuntoRepository adjuntoRepository;
    private final TicketRepository ticketRepository;
    private final AlmacenamientoArchivosService almacenamiento;
    private final SimpMessagingTemplate messagingTemplate;

    @Transactional(readOnly = true)
    public List<AdjuntoResponse> listarPorTicket(Long ticketId) {
        return adjuntoRepository.findByTicketId(ticketId).stream()
                .map(this::respuesta)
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
        if (!AlmacenamientoArchivosService.tipoPermitido(tipo)) {
            throw new BusinessException("Solo se permiten imágenes (JPG, PNG, WEBP, GIF) o archivos PDF");
        }

        byte[] contenido;
        try {
            contenido = archivo.getBytes();
        } catch (IOException e) {
            throw new BusinessException("No se pudo leer el archivo enviado");
        }

        String clave = almacenamiento.guardar(ticket.getId(), contenido, tipo);

        Adjunto adjunto;
        try {
            adjunto = adjuntoRepository.save(Adjunto.builder()
                    .ticket(ticket)
                    .urlStorage(clave)
                    .nombreArchivo(nombreParaMostrar(archivo.getOriginalFilename()))
                    .build());
        } catch (RuntimeException e) {
            almacenamiento.eliminar(clave); // que no quede un archivo sin registro en la BD
            throw e;
        }

        AdjuntoResponse response = respuesta(adjunto);

        // Igual que con los comentarios: se transmite en vivo para que el otro
        // lado (técnico o solicitante) vea el archivo aparecer sin recargar.
        if (ticket.getCodigoSeguimiento() != null) {
            messagingTemplate.convertAndSend(CanalesTicket.adjuntos(ticket.getCodigoSeguimiento()), response);
        }

        return response;
    }

    private AdjuntoResponse respuesta(Adjunto adjunto) {
        return AdjuntoResponse.desde(adjunto, almacenamiento.urlPublica(adjunto.getUrlStorage()));
    }

    /** Nombre original solo para mostrarlo: sin la ruta de la PC del usuario y dentro del largo de la columna. */
    private static String nombreParaMostrar(String original) {
        String nombre = original == null || original.isBlank() ? "archivo" : original;
        nombre = nombre.substring(Math.max(nombre.lastIndexOf('/'), nombre.lastIndexOf('\\')) + 1);
        return nombre.length() > LARGO_MAXIMO_NOMBRE ? nombre.substring(nombre.length() - LARGO_MAXIMO_NOMBRE) : nombre;
    }

    private Ticket buscarPorCodigo(UUID codigo) {
        return ticketRepository.findByCodigoSeguimiento(codigo)
                .orElseThrow(() -> new ResourceNotFoundException("Código de seguimiento no válido"));
    }
}
