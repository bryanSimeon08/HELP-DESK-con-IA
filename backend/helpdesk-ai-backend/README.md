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
| `JWT_SECRET` | En producción | Clave HS256 **en Base64** de al menos 256 bits (`openssl rand -base64 32`). Tiene un valor por defecto solo para desarrollo |
| `JWT_EXPIRATION_MS` / `JWT_REFRESH_EXPIRATION_MS` | No | Vigencia del access token (15 min) y del refresh token (7 días) |
| `DB_URL`, `DB_USER` | No | Ya apuntan por defecto al pooler del proyecto compartido |

## Levantar TODO en local, sin Supabase (recomendado para probar)

Usa un **PostgreSQL embebido** (se descarga como dependencia de Maven, no hay que instalar nada)
con el mismo `database/schema.sql`, más los usuarios de prueba de abajo. No toca la base compartida.

```bash
# Terminal 1 — base de datos local en localhost:5433 (datos en target/pg-local)
./mvnw test-compile exec:java -Dexec.mainClass=com.helpdeskai.dev.BaseDatosLocal -Dexec.classpathScope=test

# Terminal 2 — backend con el perfil "local" (application-local.yml)
./mvnw spring-boot:run -Dspring-boot.run.profiles=local

# Terminal 3 — frontend React (desde frontend/helpdesk-ai-frontend)
npm install && npm run dev        # http://localhost:4200
```

Para empezar con la base vacía de nuevo: detener la terminal 1 y borrar `target/pg-local`.
Sin `GEMINI_API_KEY` ni `MAIL_*` el sistema funciona igual: la IA queda "pendiente de análisis
manual" y no se envían correos.

## Tests

```bash
./mvnw test
```

No necesitan Supabase: corren sobre H2 en memoria. Incluyen consultas JPQL, el DAO con
EntityManager, rollback de `@Transactional`, `JwtService` (firma, vencimiento, claims) y la
cadena de seguridad completa (401/403, token alterado/vencido, refresh token).

Para probar a mano en **Postman**: importar `docs/SmartHelp.postman_collection.json` y usar
*Run collection* (los requests guardan el token en variables y validan el código HTTP esperado).

## Levantar el proyecto con Supabase (forma recomendada)

1. Crea el archivo `backend/helpdesk-ai-backend/.env` (está en `.gitignore`, **nunca se sube**):

   ```
   DB_PASSWORD=contraseña-de-la-base-de-supabase
   GEMINI_API_KEY=tu-api-key-de-google-ai-studio
   SUPABASE_URL=https://jqpxcdcrwxduzwdhqfjh.supabase.co
   SUPABASE_SERVICE_KEY=secret-key-de-supabase
   MAIL_USERNAME=correo@gmail.com
   MAIL_PASSWORD=contraseña-de-aplicacion-de-gmail
   ```

   Solo `DB_PASSWORD` es obligatoria (si falta, el script la toma de `CONTRA BD SUPA.txt`).
   Sin `GEMINI_API_KEY` la IA no clasifica ni responde en el chat (Google responde 403 y la
   API devuelve 502 "El servicio externo no está disponible").

2. Ejecuta el script, que carga el `.env` y muestra qué claves están configuradas (sin mostrar sus valores):

   ```powershell
   powershell -ExecutionPolicy Bypass -File backend\helpdesk-ai-backend\levantar-backend.ps1
   ```

## Levantar el proyecto con Supabase manualmente (PowerShell)

```powershell
$env:DB_PASSWORD = "TU_PASSWORD_AQUI"
$env:GEMINI_API_KEY = "TU_GEMINI_API_KEY_AQUI"
$env:MAIL_USERNAME = "correo@gmail.com"
$env:MAIL_PASSWORD = "contraseña-de-aplicacion-de-16-caracteres"
$env:SUPABASE_URL = "https://jqpxcdcrwxduzwdhqfjh.supabase.co"
$env:SUPABASE_SERVICE_KEY = "TU_SUPABASE_SECRET_KEY_AQUI"
.\mvnw.cmd spring-boot:run
```

## Levantar el proyecto con Supabase (Git Bash / macOS / Linux)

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

(Son los que crea `BaseDatosLocal` en la base local. Rotar estas contraseñas antes de producción.)

## Endpoints principales

| Método | Ruta | Acceso | Descripción |
|---|---|---|---|
| POST | `/api/auth/login` | Público | Login → `token` (15 min), `tipo`, `expiraEnSegundos`, `refreshToken` (7 días), `rol`. 400 si faltan campos, 401 si son incorrectos |
| POST | `/api/auth/refresh` | Público | `{ refreshToken }` → access token nuevo sin volver a pedir la contraseña |
| POST | `/api/tickets` | Público | Crear ticket como invitado |
| GET | `/api/tickets/seguimiento/{codigo}` | Público | Consultar estado por código de seguimiento |
| PUT | `/api/tickets/seguimiento/{codigo}/satisfaccion` | Público | Calificar la atención (1-5) |
| GET/POST | `/api/tickets/seguimiento/{codigo}/comentarios` | Público | Chat del solicitante |
| GET/POST | `/api/tickets/seguimiento/{codigo}/adjuntos` | Público | Adjuntar archivos (solicitante) |
| GET | `/api/tickets`, `/api/tickets/{id}` | JWT | Bandeja / detalle de ticket (JPQL con `JOIN FETCH`) |
| GET | `/api/tickets/buscar?estado=&prioridad=&texto=` | JWT | Búsqueda con filtros opcionales (JPQL con parámetros con nombre) |
| POST | `/api/tickets/cerrar-resueltos?dias=7` | JWT (ADMIN) | Cierra en bloque los resueltos sin actividad (`@Modifying`). También corre solo cada noche a las 3:00 |
| PUT | `/api/tickets/{id}/asignar` | JWT (ADMIN) | Asignar técnico |
| PUT | `/api/tickets/{id}/tomar` | JWT | Autoasignarse el ticket |
| PUT | `/api/tickets/{id}/estado` | JWT | Cambiar estado (exige `comentarioSolucion` si es RESUELTO/CERRADO) |
| GET/POST | `/api/tickets/{id}/comentarios` | JWT | Chat del técnico |
| GET/POST | `/api/tickets/{id}/adjuntos` | JWT | Adjuntar archivos (staff) |
| GET | `/api/tickets/{id}/analisis-ia` | JWT | Ver la sugerencia de la IA |
| POST | `/api/tickets/{id}/analizar-ia` | JWT | Re-disparar el análisis manualmente |
| PUT | `/api/tickets/{id}/analisis-ia/feedback` | JWT | Marcar `ACEPTADO` o `CORREGIDO` |
| GET | `/api/usuarios`, POST, PUT `/estado` | JWT (ADMIN) | Gestión del equipo (crear/activar/desactivar) |
| GET | `/api/categorias`, `/api/categorias/{id}` | Público | Listar / leer categorías |
| POST, PUT, DELETE | `/api/categorias(/{id})` | JWT (ADMIN) | CRUD de categorías (DAO con `EntityManager`) |
| GET | `/api/dashboard/resumen` | JWT (ADMIN) | Indicadores agregados |
| WS | `/ws` → `/topic/tickets/{id}(/adjuntos)` | — | Chat y adjuntos en tiempo real (STOMP/SockJS) |

## Errores de seguridad

| Código | Cuándo | Cuerpo |
|---|---|---|
| 401 | Sin token, token alterado, vencido, o un refresh token usado como access token | `{ "status": 401, "mensaje": "Token ausente, inválido o vencido..." }` |
| 403 | Token válido pero el rol no tiene permiso (p. ej. TECNICO → dashboard) | `{ "status": 403, "mensaje": "No tienes permisos..." }` |

Las reglas viven en dos capas: por **ruta y método HTTP** en `SecurityConfig` y por **método**
con `@PreAuthorize` en los controladores.

## Temas del curso (Unidad 2) en el código

| Semana | Tema | Dónde |
|---|---|---|
| 6 | Entidades JPA (`@Entity`, `@Table`, `@Id`, `@GeneratedValue`, `@Column`) | `*/Ticket.java`, `Usuario.java`, `Categoria.java`, ... |
| 6 | Patrón DAO con `EntityManager` (`persist`, `find`, `merge`, `remove`) | `categorias/CategoriaDAO.java`, `CategoriaDAOImpl.java` |
| 7 | JPQL con `@Query`, parámetros con nombre, `JOIN`, `JOIN FETCH`, `COUNT/AVG/GROUP BY` | `tickets/TicketRepository.java`, `ia/AnalisisIARepository.java` |
| 7 | `@Modifying` (UPDATE masivo) | `TicketRepository.cerrarTickets` + `TicketService.cerrarResueltosInactivos` |
| 7 | `@Transactional` en la capa Service, `readOnly`, rollback, `REQUIRES_NEW` | `*Service.java`, `email/EmailEventListener.java`, test `TransaccionRollbackTest` |
| 8 | Spring Security: usuarios desde la BD, BCrypt, roles, `SecurityFilterChain`, `@PreAuthorize`, 401 vs 403 | `security/*`, `@PreAuthorize` en controladores |
| 9 | JWT con JJWT: login, filtro `OncePerRequestFilter`, stateless, claims, expiración, refresh token | `security/JwtService.java`, `JwtAuthFilter.java`, `auth/AuthController.java` |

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
