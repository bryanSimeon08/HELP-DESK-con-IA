# SmartHelp — Backend (Spring Boot)

API REST + WebSocket del sistema de gestión de incidencias. Conectado a
PostgreSQL (Supabase) vía el **connection pooler** (Supavisor, modo
transaction, puerto 6543) — la conexión directa (`db.*.supabase.co`) no
funciona en redes sin IPv6.

## Requisitos

- Java 17+ (probado con Java 20)
- No hace falta tener Maven instalado: el proyecto incluye el Maven Wrapper (`mvnw` / `mvnw.cmd`)

## Variables de entorno

Todo el equipo comparte el mismo proyecto de Supabase, la misma cuenta de
Gmail y la misma API key de Gemini — pide estos valores reales a quien
administre el proyecto (no van en este repositorio).

| Variable | Obligatoria | Descripción |
|---|---|---|
| `DB_PASSWORD` | Sí | Contraseña de la base de datos (Supabase) |
| `GEMINI_API_KEY` | Sí (para que la IA funcione) | API key de Google AI Studio |
| `MAIL_USERNAME` | No | Correo de Gmail remitente. Si se omite, el sistema simplemente no envía correos (no falla) |
| `MAIL_PASSWORD` | No (requerida si se define `MAIL_USERNAME`) | Contraseña de aplicación de Gmail (no la contraseña normal) |
| `SUPABASE_URL` | No | URL del proyecto de Supabase, para subir adjuntos |
| `SUPABASE_SERVICE_KEY` | No (requerida si se define `SUPABASE_URL`) | Secret key de Supabase (Project Settings → API). Si se omite, la carga de adjuntos queda deshabilitada sin afectar el resto |
| `JWT_SECRET` | No | Secreto para firmar los JWT. Tiene un valor por defecto de desarrollo |
| `DB_URL`, `DB_USER` | No | Ya apuntan por defecto al pooler del proyecto compartido |

## Levantar el proyecto (PowerShell)

```powershell
$env:DB_PASSWORD = "TU_PASSWORD_AQUI"
$env:GEMINI_API_KEY = "TU_GEMINI_API_KEY_AQUI"
$env:MAIL_USERNAME = "correo@gmail.com"
$env:MAIL_PASSWORD = "contraseña-de-aplicacion-de-16-caracteres"
$env:SUPABASE_URL = "https://jqpxcdcrwxduzwdhqfjh.supabase.co"
$env:SUPABASE_SERVICE_KEY = "TU_SUPABASE_SECRET_KEY_AQUI"
.\mvnw.cmd spring-boot:run
```

## Levantar el proyecto (Git Bash / macOS / Linux)

```bash
DB_PASSWORD='TU_PASSWORD_AQUI' \
GEMINI_API_KEY='TU_GEMINI_API_KEY_AQUI' \
MAIL_USERNAME='correo@gmail.com' \
MAIL_PASSWORD='contraseña-de-aplicacion-de-16-caracteres' \
SUPABASE_URL='https://jqpxcdcrwxduzwdhqfjh.supabase.co' \
SUPABASE_SERVICE_KEY='TU_SUPABASE_SECRET_KEY_AQUI' \
./mvnw.cmd spring-boot:run
```

La API queda en `http://localhost:8080`. Swagger UI: `http://localhost:8080/swagger-ui.html`.

## Usuarios de prueba

```
admin@helpdeskai.com     / Admin123!   (rol ADMIN)
tecnico@helpdeskai.com   / Tecnico123! (rol TECNICO)
```

(Rotar estas contraseñas antes de producción.)

## Endpoints principales

| Método | Ruta | Acceso | Descripción |
|---|---|---|---|
| POST | `/api/auth/login` | Público | Login de técnico/administrador → JWT |
| POST | `/api/tickets` | Público | Crear ticket como invitado |
| GET | `/api/tickets/seguimiento/{codigo}` | Público | Consultar estado por código de seguimiento |
| PUT | `/api/tickets/seguimiento/{codigo}/satisfaccion` | Público | Calificar la atención (1-5) |
| GET/POST | `/api/tickets/seguimiento/{codigo}/comentarios` | Público | Chat del solicitante |
| GET/POST | `/api/tickets/seguimiento/{codigo}/adjuntos` | Público | Adjuntar archivos (solicitante) |
| GET | `/api/tickets`, `/api/tickets/{id}` | JWT | Bandeja / detalle de ticket |
| PUT | `/api/tickets/{id}/asignar` | JWT (ADMIN) | Asignar técnico |
| PUT | `/api/tickets/{id}/tomar` | JWT | Autoasignarse el ticket |
| PUT | `/api/tickets/{id}/estado` | JWT | Cambiar estado (exige `comentarioSolucion` si es RESUELTO/CERRADO) |
| GET/POST | `/api/tickets/{id}/comentarios` | JWT | Chat del técnico |
| GET/POST | `/api/tickets/{id}/adjuntos` | JWT | Adjuntar archivos (staff) |
| GET | `/api/tickets/{id}/analisis-ia` | JWT | Ver la sugerencia de la IA |
| POST | `/api/tickets/{id}/analizar-ia` | JWT | Re-disparar el análisis manualmente |
| PUT | `/api/tickets/{id}/analisis-ia/feedback` | JWT | Marcar `ACEPTADO` o `CORREGIDO` |
| GET | `/api/usuarios`, POST, PUT `/estado` | JWT (ADMIN) | Gestión del equipo (crear/activar/desactivar) |
| GET | `/api/categorias` | Público | Listar categorías |
| GET | `/api/dashboard/resumen` | JWT (ADMIN) | Indicadores agregados |
| WS | `/ws` → `/topic/tickets/{id}(/adjuntos)` | — | Chat y adjuntos en tiempo real (STOMP/SockJS) |

## Motor de IA (Gemini)

Al crear un ticket, un listener asíncrono (`AFTER_COMMIT`) llama a Gemini con
un prompt estructurado y `responseSchema` para clasificar (`categoria`,
`prioridad`, `resumen`, `confianza`) — nunca "conversa" en esta llamada. Ese
resultado calcula además el vencimiento de SLA y dispara el saludo inicial
del chat. Mientras el ticket no tenga técnico asignado, cada mensaje del
solicitante dispara una segunda llamada conversacional (`responderChat`); en
cuanto un técnico toma el ticket, la IA se retira automáticamente.

Notas encontradas en la práctica:
- Los modelos "flash" de Gemini devuelven **503 (alta demanda)** con cierta
  frecuencia — `GeminiClient` reintenta 3 veces con backoff antes de rendirse.
- Se usa `gemini-flash-lite-latest` por defecto. Cambiable con `GEMINI_MODEL`.
- Si el análisis falla, el ticket sigue siendo 100% utilizable de forma
  manual — el análisis solo queda pendiente.
- La IA nunca finge haber visto una imagen adjunta: el prompt le aclara que
  solo recibe texto.
