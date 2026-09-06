package com.helpdeskai.email;

import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class EmailService {

    private static final Logger log = LoggerFactory.getLogger(EmailService.class);

    private final JavaMailSender mailSender;

    @Value("${app.mail.remitente}")
    private String remitente;

    @Value("${app.mail.frontend-url}")
    private String frontendUrl;

    public void enviarCodigoSeguimiento(String destinatario, String nombreSolicitante, String tituloTicket, String codigoSeguimiento) {
        if (remitente == null || remitente.isBlank()) {
            log.warn("MAIL_USERNAME no configurado: no se envía correo de seguimiento (ticket seguirá funcionando igual).");
            return;
        }

        String enlace = frontendUrl + "/seguimiento?codigo=" + codigoSeguimiento;
        String html = """
                <div style="font-family: Arial, sans-serif; max-width: 480px; margin: auto;">
                  <h2 style="color:#1b6fc4;">SmartHelp</h2>
                  <p>Hola %s,</p>
                  <p>Recibimos tu solicitud: <strong>%s</strong></p>
                  <p>Tu código de seguimiento es:</p>
                  <p style="font-size: 20px; font-weight: bold; background:#e8f1fb; color:#0f4c87; padding:10px 16px; border-radius:8px; display:inline-block;">%s</p>
                  <p>Puedes consultar el estado de tu ticket en cualquier momento aquí:</p>
                  <p><a href="%s" style="color:#1b6fc4;">%s</a></p>
                  <p style="color:#64748b; font-size: 13px; margin-top: 24px;">Este correo fue generado automáticamente por SmartHelp.</p>
                </div>
                """.formatted(nombreSolicitante, tituloTicket, codigoSeguimiento, enlace, enlace);

        try {
            MimeMessage mensaje = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(mensaje, "UTF-8");
            helper.setFrom(remitente);
            helper.setTo(destinatario);
            helper.setSubject("Tu ticket fue registrado — código " + codigoSeguimiento);
            helper.setText(html, true);
            mailSender.send(mensaje);
            log.info("Correo de seguimiento enviado a {}", destinatario);
        } catch (Exception e) {
            log.warn("No se pudo enviar el correo de seguimiento a {}. El ticket sigue creado normalmente.", destinatario, e);
        }
    }

    public void enviarCambioEstado(String destinatario, String nombreSolicitante, String tituloTicket,
                                    String estadoNuevo, String comentarioSolucion, String codigoSeguimiento) {
        if (remitente == null || remitente.isBlank()) {
            log.warn("MAIL_USERNAME no configurado: no se envía correo de cambio de estado.");
            return;
        }

        String enlace = frontendUrl + "/seguimiento?codigo=" + codigoSeguimiento;
        String mensajeEstado = switch (estadoNuevo) {
            case "EN_PROGRESO" -> "Un técnico ya está atendiendo tu ticket.";
            case "RESUELTO" -> "¡Buenas noticias! Tu ticket fue marcado como resuelto.";
            case "CERRADO" -> "Tu ticket fue cerrado.";
            default -> "El estado de tu ticket cambió a " + estadoNuevo + ".";
        };
        String bloqueSolucion = (comentarioSolucion != null && !comentarioSolucion.isBlank())
                ? "<p><strong>Solución documentada por el técnico:</strong></p><p style=\"background:#f6f7fb; padding:10px 16px; border-radius:8px;\">%s</p>".formatted(comentarioSolucion)
                : "";

        String html = """
                <div style="font-family: Arial, sans-serif; max-width: 480px; margin: auto;">
                  <h2 style="color:#1b6fc4;">SmartHelp</h2>
                  <p>Hola %s,</p>
                  <p>%s</p>
                  <p>Ticket: <strong>%s</strong></p>
                  %s
                  <p>Puedes ver el detalle y conversar con el equipo aquí:</p>
                  <p><a href="%s" style="color:#1b6fc4;">%s</a></p>
                  <p style="color:#64748b; font-size: 13px; margin-top: 24px;">Este correo fue generado automáticamente por SmartHelp.</p>
                </div>
                """.formatted(nombreSolicitante, mensajeEstado, tituloTicket, bloqueSolucion, enlace, enlace);

        try {
            MimeMessage mensaje = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(mensaje, "UTF-8");
            helper.setFrom(remitente);
            helper.setTo(destinatario);
            helper.setSubject("Actualización de tu ticket — " + tituloTicket);
            helper.setText(html, true);
            mailSender.send(mensaje);
            log.info("Correo de cambio de estado ({}) enviado a {}", estadoNuevo, destinatario);
        } catch (Exception e) {
            log.warn("No se pudo enviar el correo de cambio de estado a {}.", destinatario, e);
        }
    }
}
