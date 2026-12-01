package com.helpdeskai.email;

import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.springframework.web.util.HtmlUtils;

/**
 * Correos al solicitante. Todo texto que escribió una persona (nombre, título, solución)
 * se escapa antes de meterlo en el HTML: el formulario de tickets es público, y sin esto
 * alguien podría poner etiquetas o enlaces propios en un correo que sale desde nuestra cuenta.
 */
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

        String html = htmlCodigoSeguimiento(nombreSolicitante, tituloTicket, codigoSeguimiento, enlaceSeguimiento(codigoSeguimiento));

        try {
            enviar(destinatario, "Tu ticket fue registrado — código " + codigoSeguimiento, html);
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

        String html = htmlCambioEstado(nombreSolicitante, tituloTicket, estadoNuevo, comentarioSolucion,
                enlaceSeguimiento(codigoSeguimiento));

        try {
            enviar(destinatario, "Actualización de tu ticket — " + enUnaLinea(tituloTicket), html);
            log.info("Correo de cambio de estado ({}) enviado a {}", estadoNuevo, destinatario);
        } catch (Exception e) {
            log.warn("No se pudo enviar el correo de cambio de estado a {}.", destinatario, e);
        }
    }

    /** Enlace para restablecer la contraseña del personal. El enlace nunca se escribe en el log. */
    public void enviarRecuperacionClave(String destinatario, String nombre, String enlace, long minutosVigencia) {
        if (remitente == null || remitente.isBlank()) {
            log.warn("MAIL_USERNAME no configurado: no se pudo enviar el enlace para restablecer la contraseña de {}.", destinatario);
            return;
        }
        try {
            enviar(destinatario, "Restablece tu contraseña de SmartHelp", htmlRecuperacionClave(nombre, enlace, minutosVigencia));
            log.info("Correo para restablecer la contraseña enviado a {}", destinatario);
        } catch (Exception e) {
            log.warn("No se pudo enviar el correo para restablecer la contraseña a {}.", destinatario, e);
        }
    }

    // ---------- Contenido (package-private para poder probarlo sin enviar correos) ----------

    static String htmlRecuperacionClave(String nombre, String enlace, long minutosVigencia) {
        return """
                <div style="font-family: Arial, sans-serif; max-width: 480px; margin: auto;">
                  <h2 style="color:#1b6fc4;">SmartHelp</h2>
                  <p>Hola %s,</p>
                  <p>Recibimos una solicitud para restablecer la contraseña de tu cuenta.</p>
                  <p><a href="%s" style="display:inline-block; background:#1b6fc4; color:#fff; padding:10px 18px; border-radius:8px; text-decoration:none;">Crear una contraseña nueva</a></p>
                  <p>El enlace sirve una sola vez y vence en %d minutos.</p>
                  <p style="color:#64748b; font-size: 13px;">Si no fuiste tú, ignora este correo: tu contraseña actual sigue funcionando.</p>
                  <p style="color:#64748b; font-size: 13px; margin-top: 24px;">Este correo fue generado automáticamente por SmartHelp.</p>
                </div>
                """.formatted(esc(nombre), esc(enlace), minutosVigencia);
    }

    static String htmlCodigoSeguimiento(String nombreSolicitante, String tituloTicket, String codigoSeguimiento, String enlace) {
        return """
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
                """.formatted(esc(nombreSolicitante), esc(tituloTicket), esc(codigoSeguimiento), esc(enlace), esc(enlace));
    }

    static String htmlCambioEstado(String nombreSolicitante, String tituloTicket, String estadoNuevo,
                                   String comentarioSolucion, String enlace) {
        String mensajeEstado = switch (estadoNuevo) {
            case "EN_PROGRESO" -> "Un técnico ya está atendiendo tu ticket.";
            case "RESUELTO" -> "¡Buenas noticias! Tu ticket fue marcado como resuelto.";
            case "CERRADO" -> "Tu ticket fue cerrado.";
            default -> "El estado de tu ticket cambió a " + esc(estadoNuevo) + ".";
        };
        // Se respetan los saltos de línea que escribió el técnico, ya con el texto escapado.
        String bloqueSolucion = (comentarioSolucion != null && !comentarioSolucion.isBlank())
                ? "<p><strong>Solución documentada por el técnico:</strong></p><p style=\"background:#f6f7fb; padding:10px 16px; border-radius:8px;\">%s</p>"
                        .formatted(esc(comentarioSolucion).replace("\n", "<br>"))
                : "";

        return """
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
                """.formatted(esc(nombreSolicitante), mensajeEstado, esc(tituloTicket), bloqueSolucion, esc(enlace), esc(enlace));
    }

    private String enlaceSeguimiento(String codigoSeguimiento) {
        return frontendUrl + "/seguimiento?codigo=" + codigoSeguimiento;
    }

    private void enviar(String destinatario, String asunto, String html) throws Exception {
        MimeMessage mensaje = mailSender.createMimeMessage();
        MimeMessageHelper helper = new MimeMessageHelper(mensaje, "UTF-8");
        helper.setFrom(remitente);
        helper.setTo(destinatario);
        helper.setSubject(asunto);
        helper.setText(html, true);
        mailSender.send(mensaje);
    }

    private static String esc(String texto) {
        return texto == null ? "" : HtmlUtils.htmlEscape(texto, "UTF-8");
    }

    /** El asunto de un correo no puede llevar saltos de línea. */
    private static String enUnaLinea(String texto) {
        return texto == null ? "" : texto.replaceAll("[\\r\\n]+", " ").trim();
    }
}
