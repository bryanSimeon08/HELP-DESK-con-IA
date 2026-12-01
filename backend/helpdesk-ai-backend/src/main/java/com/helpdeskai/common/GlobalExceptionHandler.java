package com.helpdeskai.common;

import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.validation.FieldError;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.client.RestClientException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Un solo lugar para convertir excepciones en respuestas JSON con el mismo formato:
 *
 * <pre>
 * { "timestamp": "...", "status": 400, "error": "Bad Request",
 *   "mensaje": "Hay campos con datos inválidos", "ruta": "/api/tickets",
 *   "errores": { "titulo": "El título es obligatorio" } }
 * </pre>
 *
 * Las claves de "errores" coinciden con los nombres de los campos del formulario de Angular,
 * que así muestra cada mensaje debajo de su campo. Nunca se devuelve una traza de Java: el
 * detalle técnico de un error no previsto solo va al log del servidor.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    // ---------- 400 Bad Request ----------

    // @Valid en el controlador: un mensaje por cada campo inválido.
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Object> handleValidation(MethodArgumentNotValidException ex, HttpServletRequest req) {
        Map<String, String> errores = new LinkedHashMap<>();
        for (FieldError error : ex.getBindingResult().getFieldErrors()) {
            errores.putIfAbsent(error.getField(), error.getDefaultMessage());
        }
        return build(HttpStatus.BAD_REQUEST, "Hay campos con datos inválidos", req, errores);
    }

    // JSON mal escrito o con un valor que no se puede convertir (p. ej. un estado que no existe).
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<Object> handleJsonInvalido(HttpMessageNotReadableException ex, HttpServletRequest req) {
        return build(HttpStatus.BAD_REQUEST, "El cuerpo de la petición no es un JSON válido o tiene valores no permitidos.", req, null);
    }

    // Un parámetro de la URL con un tipo incorrecto: /api/tickets/abc o un código de seguimiento que no es UUID.
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<Object> handleTipoInvalido(MethodArgumentTypeMismatchException ex, HttpServletRequest req) {
        return build(HttpStatus.BAD_REQUEST, "El valor de '" + ex.getName() + "' no es válido.", req, null);
    }

    // El servidor rechaza un dato al compararlo con la base (contraseña actual incorrecta, enlace vencido...).
    @ExceptionHandler(CampoInvalidoException.class)
    public ResponseEntity<Object> handleCampoInvalido(CampoInvalidoException ex, HttpServletRequest req) {
        return build(HttpStatus.BAD_REQUEST, "Hay campos con datos inválidos", req, Map.of(ex.getCampo(), ex.getMessage()));
    }

    // ---------- 401 / 403 / 404 / 409 / 422 / 429 ----------

    // Cuenta bloqueada temporalmente por intentos fallidos de inicio de sesión.
    @ExceptionHandler(DemasiadosIntentosException.class)
    public ResponseEntity<Object> handleDemasiadosIntentos(DemasiadosIntentosException ex, HttpServletRequest req) {
        return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                .header("Retry-After", String.valueOf(ex.getSegundosParaReintentar()))
                .body(RespuestaError.cuerpo(HttpStatus.TOO_MANY_REQUESTS, ex.getMessage(), req.getRequestURI(), null));
    }

    @ExceptionHandler(BadCredentialsException.class)
    public ResponseEntity<Object> handleBadCredentials(BadCredentialsException ex, HttpServletRequest req) {
        return build(HttpStatus.UNAUTHORIZED, ex.getMessage(), req, null);
    }

    // @PreAuthorize en un controlador: sin esto, el manejador genérico lo convertiría en 500.
    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<Object> handleAccesoDenegado(AccessDeniedException ex, HttpServletRequest req) {
        return build(HttpStatus.FORBIDDEN, "No tienes permisos para realizar esta acción.", req, null);
    }

    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<Object> handleNotFound(ResourceNotFoundException ex, HttpServletRequest req) {
        return build(HttpStatus.NOT_FOUND, ex.getMessage(), req, null);
    }

    // Dato repetido (correo de usuario, nombre de categoría): 409 con el error en su campo.
    @ExceptionHandler(RecursoDuplicadoException.class)
    public ResponseEntity<Object> handleDuplicado(RecursoDuplicadoException ex, HttpServletRequest req) {
        return build(HttpStatus.CONFLICT, "No se pudo guardar: el dato ya existe.", req, Map.of(ex.getCampo(), ex.getMessage()));
    }

    // Ej.: borrar un registro que otra tabla todavía referencia (clave foránea).
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<Object> handleIntegridad(DataIntegrityViolationException ex, HttpServletRequest req) {
        return build(HttpStatus.CONFLICT, "La operación viola una restricción de la base de datos (el registro está en uso o duplicado).", req, null);
    }

    // Regla de negocio (cerrar sin solución, transición de estado no permitida...).
    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<Object> handleBusiness(BusinessException ex, HttpServletRequest req) {
        return build(HttpStatus.UNPROCESSABLE_ENTITY, ex.getMessage(), req, null);
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<Object> handleMaxUploadSize(MaxUploadSizeExceededException ex, HttpServletRequest req) {
        return build(HttpStatus.PAYLOAD_TOO_LARGE, "El archivo supera el tamaño máximo permitido (10MB)", req, null);
    }

    // ---------- 502 / 500 ----------

    // Falla de un servicio externo (la API de Gemini): no es culpa del cliente
    // ni de su sesión, así que se responde 502 con un mensaje claro.
    @ExceptionHandler(RestClientException.class)
    public ResponseEntity<Object> handleServicioExterno(RestClientException ex, HttpServletRequest req) {
        return build(HttpStatus.BAD_GATEWAY, "El servicio de IA no está disponible. Revisa su API key o intenta más tarde.", req, null);
    }

    /**
     * Cualquier otra excepción. Las de Spring MVC que ya traen su código (ruta inexistente 404,
     * método no permitido 405, parámetro faltante 400...) lo conservan; el resto es un error no
     * previsto: 500 con un mensaje amigable y el detalle solo en el log.
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<Object> handleInesperado(Exception ex, HttpServletRequest req) {
        if (ex instanceof ErrorResponse respuestaSpring) {
            HttpStatusCode status = respuestaSpring.getStatusCode();
            String mensaje = switch (status.value()) {
                case 404 -> "El recurso solicitado no existe. Revisa la URL.";
                case 405 -> "El método " + req.getMethod() + " no está permitido en esta ruta.";
                // Típico desde el frontend: enviar JSON.stringify(objeto) (text/plain) en vez del objeto.
                case 415 -> "Tipo de contenido no soportado. Envía el cuerpo como JSON (Content-Type: application/json).";
                default -> "La petición no es válida.";
            };
            return build(status, mensaje, req, null);
        }
        log.error("Error no previsto en {} {}", req.getMethod(), req.getRequestURI(), ex);
        return build(HttpStatus.INTERNAL_SERVER_ERROR,
                "Ocurrió un error inesperado. Intenta nuevamente en unos minutos.", req, null);
    }

    private ResponseEntity<Object> build(HttpStatusCode status, String mensaje, HttpServletRequest req,
                                         Map<String, String> errores) {
        return ResponseEntity.status(status).body(RespuestaError.cuerpo(status, mensaje, req.getRequestURI(), errores));
    }
}
