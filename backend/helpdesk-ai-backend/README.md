# SmartHelp — Backend (Spring Boot)

API REST + WebSocket del sistema de gestión de incidencias, sobre **PostgreSQL**
(por defecto, la base `helpdesk` del PostgreSQL instalado en tu PC). Los adjuntos
se guardan en una carpeta del servidor.

## Requisitos

- Java 17+ (probado con Java 20)
- PostgreSQL 13+ (probado con PostgreSQL 18 en Windows)
- No hace falta tener Maven instalado: el proyecto incluye el Maven Wrapper (`mvnw` / `mvnw.cmd`)

## Variables de entorno

Van en `backend/helpdesk-ai-backend/.env` (está en `.gitignore`, **nunca se sube**).
`database/crear-bd-local.ps1` escribe solas las de la base y `JWT_SECRET`; la cuenta de
Gmail y la API key de Gemini pídelas a quien administre el proyecto.

| Variable | Obligatoria | Descripción |
|---|---|---|
| `DB_URL`, `DB_USER`, `DB_PASSWORD` | Sí | Conexión a PostgreSQL. Por defecto `jdbc:postgresql://localhost:5432/helpdesk`, usuario `helpdesk` |
| `JWT_SECRET` | Sí | Clave HS256 **en Base64** de al menos 256 bits (`openssl rand -base64 32`). **No tiene valor por defecto**: sin ella el backend no arranca (`levantar-backend.ps1` usa una temporal si falta) |
| `GEMINI_API_KEY` | Sí (para que la IA funcione) | API key de Google AI Studio |
| `MAIL_USERNAME` | No | Correo de Gmail remitente. Si se omite, el sistema simplemente no envía correos (no falla) |
| `MAIL_PASSWORD` | No (requerida si se define `MAIL_USERNAME`) | Contraseña de aplicación de Gmail (no la contraseña normal) |
| `STORAGE_DIR` | No | Carpeta de los adjuntos. Por defecto `adjuntos/` junto al backend |
| `BACKEND_URL` | No | URL pública del backend, para armar el enlace de los adjuntos. Por defecto `http://localhost:8080` |
| `CORS_ORIGINS` | No (Sí en producción) | Orígenes del frontend que pueden llamar a la API, separados por comas. Por defecto `http://localhost:4200`. En producción, el dominio real (`https://soporte.miempresa.com`). `*` no se acepta |
| `FRONTEND_URL` | No | URL del frontend para los enlaces de los correos (seguimiento y "restablecer contraseña"). Por defecto `http://localhost:4200` |
| `ADMIN_EMAIL` / `ADMIN_PASSWORD` / `ADMIN_NOMBRE` | No (Sí en una instalación nueva) | Primer administrador: se crea al arrancar si el correo no existe. Nunca cambia la clave de una cuenta que ya tiene una |
| `PRIVACIDAD_RESPONSABLE`, `PRIVACIDAD_RUC`, `PRIVACIDAD_DIRECCION`, `PRIVACIDAD_CORREO` | Sí en producción | Datos del responsable del tratamiento que muestra la política de privacidad (Ley 29733) |
| `PRIVACIDAD_MESES_RETENCION` | No | Meses que se conservan los datos del solicitante tras cerrar su ticket (24; 0 = no anonimizar) |
| `FORWARD_HEADERS_STRATEGY` | No | `native` detrás de nginx/Caddy (Docker) para leer la IP real del cliente. Por defecto `none` |
| `JWT_EXPIRATION_MS` / `JWT_REFRESH_EXPIRATION_MS` | No | Vigencia del access token (15 min) y del refresh token (7 días) |

## Levantar el proyecto (forma recomendada)

1. **Una sola vez**, crea la base (pide la clave del usuario `postgres` que elegiste al instalar PostgreSQL):

   ```powershell
   powershell -ExecutionPolicy Bypass -File database\crear-bd-local.ps1
   ```

   Crea el usuario y la base `helpdesk`, carga el esquema inicial con los usuarios de prueba
   y guarda `DB_URL`, `DB_USER`, `DB_PASSWORD` y `JWT_SECRET` en el `.env`. No borra nada: si la
   base ya tiene tablas, no la toca.

2. Agrega al `.env` las claves de Gemini y Gmail (opcionales):

   ```
   GEMINI_API_KEY=tu-api-key-de-google-ai-studio
   MAIL_USERNAME=correo@gmail.com
   MAIL_PASSWORD=contraseña-de-aplicacion-de-gmail
   ```

   Sin `GEMINI_API_KEY` la IA no clasifica ni responde en el chat (el ticket queda "pendiente de
   análisis"). Sin `MAIL_*` no se envían correos. Todo lo demás funciona igual.

   Los cambios de esquema los aplica **Flyway** solo al arrancar (`src/main/resources/db/migration`,
   un archivo `V<n>__descripcion.sql` por cambio). Una base creada antes de usar Flyway se toma como
   si ya tuviera la V1 y recibe de la V2 en adelante (todas usan `IF NOT EXISTS`, no borran datos).
   **Nunca edites un `V*.sql` ya aplicado**: Flyway compara su checksum y el backend no arranca.

3. Levanta el backend (carga el `.env` y muestra qué claves están configuradas, sin mostrar sus valores):

   ```powershell
   powershell -ExecutionPolicy Bypass -File backend\helpdesk-ai-backend\levantar-backend.ps1
   ```

### Traer los datos del antiguo proyecto de Supabase

El proyecto empezó en Supabase. Para copiar sus tablas, datos y adjuntos a la base local:

```powershell
powershell -ExecutionPolicy Bypass -File database\crear-bd-local.ps1 -SinEsquema   # base vacía
powershell -ExecutionPolicy Bypass -File database\migrar-desde-supabase.ps1
```

Necesita que el proyecto de Supabase esté activo (si está pausado, reanúdalo desde su dashboard)
y toma su clave de `CONTRA BD SUPA.txt`. Deja un respaldo en `database/respaldo-supabase-*.sql`
(con datos personales, por eso está en `.gitignore`).

## Levantar TODO sin instalar PostgreSQL

Usa un **PostgreSQL embebido** (se descarga como dependencia de Maven, no hay que instalar nada)
con el mismo esquema inicial (Flyway aplica el resto al arrancar), más los usuarios de prueba de abajo. No toca tu base real.

```bash
# Terminal 1 — base de datos local en localhost:5433 (datos en target/pg-local)
./mvnw test-compile exec:java -Dexec.mainClass=com.helpdeskai.dev.BaseDatosLocal -Dexec.classpathScope=test

# Terminal 2 — backend con el perfil "local" (application-local.yml)
./mvnw spring-boot:run -Dspring-boot.run.profiles=local

# Terminal 3 — frontend Angular (desde frontend/helpdesk-ai-frontend)
npm install && npm start          # http://localhost:4200
```

Para empezar con la base vacía de nuevo: detener la terminal 1 y borrar `target/pg-local`.
Sin `GEMINI_API_KEY` ni `MAIL_*` el sistema funciona igual: la IA queda "pendiente de análisis
manual" y no se envían correos.

## Tests

```bash
./mvnw test
```

No necesitan PostgreSQL: corren sobre H2 en memoria. Incluyen consultas JPQL, el DAO con
EntityManager, rollback de `@Transactional`, `JwtService` (firma, vencimiento, claims), la
cadena de seguridad completa (401/403, token alterado/vencido, refresh token), el filtro de
canales WebSocket, el límite de peticiones públicas, el escape de los correos, los adjuntos y la
integración con el frontend (`IntegracionFrontendTest`: preflight CORS, DTO, 404/405/415, Swagger).

Para probar a mano en **Postman**: importar `docs/SmartHelp.postman_collection.json` y usar
*Run collection* (los requests guardan el token en variables y validan el código HTTP esperado).

## Levantar sin el script (Git Bash / macOS / Linux)

```bash
DB_PASSWORD='CLAVE_DEL_USUARIO_HELPDESK' \
JWT_SECRET="$(openssl rand -base64 32)" \
GEMINI_API_KEY='TU_GEMINI_API_KEY_AQUI' \
./mvnw spring-boot:run
```

La API queda en `http://localhost:8080`. Swagger UI: `http://localhost:8080/swagger-ui.html`.

## Usuarios de prueba

```
admin@helpdeskai.com     / Admin123!   (rol ADMIN)
tecnico@helpdeskai.com   / Tecnico123! (rol TECNICO)
```

(Los crean `database/crear-bd-local.ps1` y `BaseDatosLocal`. Cambiar estas contraseñas antes de usar datos reales.)

## Endpoints principales

| Método | Ruta | Acceso | Descripción |
|---|---|---|---|
| POST | `/api/auth/login` | Público | Login → `token` (15 min), `tipo`, `expiraEnSegundos`, `refreshToken` (7 días), `rol`. 400 si faltan campos, 401 si son incorrectos |
| POST | `/api/auth/refresh` | Público | `{ refreshToken }` → access token nuevo sin volver a pedir la contraseña. 401 si la sesión se cerró |
| POST | `/api/auth/logout` | Público | `{ refreshToken }` → 204. Revoca la sesión: su access y su refresh token dejan de servir |
| POST | `/api/auth/olvide-clave` | Público | `{ email }` → 202 siempre (no revela si el correo existe). Envía un enlace de un solo uso que vence en 30 min |
| POST | `/api/auth/restablecer-clave` | Público | `{ token, claveNueva, confirmarClave }` → 204. Cierra todas las sesiones y desbloquea la cuenta. 400 si el enlace venció o ya se usó |
| GET | `/api/privacidad` | Público | Versión de la política de privacidad, datos del responsable y plazo de conservación |
| POST | `/api/tickets` | Público | Crear ticket como invitado. Exige `aceptaPrivacidad: true` (Ley 29733); se guarda la fecha y la versión aceptada |
| GET | `/api/tickets/seguimiento/{codigo}` | Público | Consultar estado por código de seguimiento |
| PUT | `/api/tickets/seguimiento/{codigo}/satisfaccion` | Público | Calificar la atención (1-5) |
| GET/POST | `/api/tickets/seguimiento/{codigo}/comentarios` | Público | Chat del solicitante |
| GET/POST | `/api/tickets/seguimiento/{codigo}/adjuntos` | Público | Adjuntar archivos (solicitante) |
| GET | `/api/tickets`, `/api/tickets/{id}` | JWT | Bandeja / detalle de ticket (JPQL con `JOIN FETCH`) |
| GET | `/api/tickets/buscar?estado=&prioridad=&texto=` | JWT | Búsqueda con filtros opcionales (JPQL con parámetros con nombre) |
| POST | `/api/tickets/cerrar-resueltos?dias=7` | JWT (ADMIN) | Cierra en bloque los resueltos sin actividad (`@Modifying`). También corre solo cada noche a las 3:00 |
| PUT | `/api/tickets/{id}/asignar` | JWT (ADMIN) | Asignar a un técnico **activo** (no a administradores ni inactivos) |
| PUT | `/api/tickets/{id}/tomar` | JWT | Autoasignarse un ticket libre (no se le puede quitar a otro técnico) |
| PUT | `/api/tickets/{id}/estado` | JWT | Cambiar estado (exige `comentarioSolucion` si es RESUELTO/CERRADO; ver reglas abajo) |
| GET/POST | `/api/tickets/{id}/comentarios` | JWT | Chat del técnico |
| GET/POST | `/api/tickets/{id}/adjuntos` | JWT | Adjuntar archivos (staff) |
| GET | `/api/tickets/{id}/analisis-ia` | JWT | Ver la sugerencia de la IA |
| POST | `/api/tickets/{id}/analizar-ia` | JWT | Re-disparar el análisis manualmente |
| PUT | `/api/tickets/{id}/analisis-ia/feedback` | JWT | Marcar `ACEPTADO` o `CORREGIDO` |
| GET | `/api/usuarios`, POST, PUT `/estado` | JWT (ADMIN) | Gestión del equipo (crear/activar/desactivar). Al crear se pide `confirmarPassword`. Desactivar cierra sus sesiones |
| PUT | `/api/usuarios/{id}` | JWT (ADMIN) | Editar nombre, correo y rol. 409 si el correo es de otra cuenta; si cambia correo o rol se cierran sus sesiones |
| PUT | `/api/usuarios/{id}/clave` | JWT (ADMIN) | Fijar una contraseña nueva a otra cuenta (la desbloquea y cierra sus sesiones) |
| GET | `/api/perfil` | JWT | Datos del usuario con sesión ("Mi cuenta") |
| PUT | `/api/perfil/clave` | JWT | `{ claveActual, claveNueva, confirmarClave }` → 204. Cierra sus otras sesiones; 400 si la actual no es correcta |
| GET | `/api/categorias`, `/api/categorias/{id}` | Público | Listar / leer categorías |
| POST, PUT, DELETE | `/api/categorias(/{id})` | JWT (ADMIN) | CRUD de categorías (DAO con `EntityManager`) |
| GET | `/api/dashboard/resumen` | JWT (ADMIN) | Indicadores agregados |
| GET | `/archivos/tickets/{id}/{uuid}.{ext}` | Público (URL imposible de adivinar) | Descargar un adjunto guardado en disco |
| WS | `/ws` → `/topic/seguimiento/{codigo}(/adjuntos\|/ticket)` | Código de seguimiento | Chat, adjuntos y estado del ticket en tiempo real (STOMP/SockJS). Solo se permite suscribirse con un código exacto; los clientes no pueden publicar |

**Reglas de estado** (`TicketService`):

- NUEVO → EN_PROGRESO, RESUELTO o CERRADO · EN_PROGRESO → RESUELTO o CERRADO · RESUELTO → EN_PROGRESO
  (reabrir) o CERRADO · CERRADO es definitivo.
- Un técnico solo cambia el estado de **sus** tickets; si el ticket está libre, al trabajarlo lo toma
  (y la IA deja de responder). El administrador puede cambiar cualquiera.
- Cada cambio de técnico queda en `historial_asignaciones` (quién lo tenía, a quién pasó y quién lo hizo).
- Los cambios del ticket (estado, técnico, prioridad, SLA, calificación) se envían en vivo por
  `/topic/seguimiento/{codigo}/ticket`, siempre **después** de confirmar la transacción.

Las rutas públicas que escriben datos o prueban credenciales (crear ticket, chat y adjuntos del
solicitante, login, "olvidé mi contraseña") tienen un **límite por IP** (por defecto 5 tickets, 20
mensajes, 10 adjuntos, 20 logins y 5 pedidos de enlace cada 10 minutos, ver `app.limites` en
`application.yml`); al pasarlo responden **429**.

## Cuentas y sesiones

- **Sesiones revocables**: cada login crea una fila en `sesiones` y su id viaja en los tokens (claim
  `sid`). El filtro JWT rechaza un token cuya sesión se cerró, aunque su firma y su fecha sigan vigentes.
  Se cierran al salir, al cambiar la contraseña (las demás), al desactivar al usuario o cambiarle el
  correo o el rol, y al restablecer la contraseña (todas).
- **Bloqueo por intentos**: 5 contraseñas incorrectas seguidas bloquean la cuenta 15 minutos (429 con
  `Retry-After`). Mientras dure ni la clave correcta entra. Se desbloquea sola, al restablecer la
  contraseña o cuando el administrador le pone una nueva (`app.cuentas` en `application.yml`).
- **Recuperar contraseña**: el enlace lleva un token aleatorio de 256 bits; en la base solo se guarda su
  hash SHA-256, vence en 30 minutos, sirve una vez y pedir otro anula el anterior.
- **Reglas del equipo**: nadie puede desactivarse, quitarse el rol de administrador ni fijarse la clave
  desde "Equipo", y siempre queda al menos un administrador activo.
- Las sesiones y enlaces vencidos se borran cada madrugada.

## Privacidad (Ley 29733)

- El formulario público exige aceptar la política (`aceptaPrivacidad`); se guarda la fecha y la versión
  aceptada en `solicitantes`.
- La política (`/privacidad` en el frontend) muestra los datos del responsable configurados con las
  variables `PRIVACIDAD_*`; mientras falten aparece "[COMPLETAR]".
- Cada noche se anonimizan nombre, correo y celular de los solicitantes cuyos tickets están cerrados
  hace más de `PRIVACIDAD_MESES_RETENCION` meses. Limitación: el texto libre (descripción, chat,
  adjuntos) no se modifica.

## Formato de los errores

Todas las respuestas de error tienen el mismo cuerpo (`common/RespuestaError`), las arme
`GlobalExceptionHandler` o un filtro que responde antes del controlador (401/403 de Spring
Security, 429 del límite de peticiones):

```json
{
  "timestamp": "2026-11-17T22:10:00",
  "status": 409,
  "error": "Conflict",
  "mensaje": "No se pudo guardar: el dato ya existe.",
  "ruta": "/api/usuarios",
  "errores": { "email": "Ya existe un usuario registrado con ese correo." }
}
```

`errores` (opcional) trae un mensaje **por campo**: el frontend lo muestra debajo de ese campo.

| Código | Cuándo |
|---|---|
| 400 | Campos inválidos (`@Valid`, con `errores`), JSON mal formado o un parámetro con tipo incorrecto (`/api/tickets/abc`) |
| 401 / 403 | Ver "Errores de seguridad" |
| 404 | El recurso no existe o la ruta está mal escrita |
| 405 | Método HTTP no permitido en esa ruta (p. ej. `DELETE /api/auth/login`) |
| 415 | El cuerpo no se envió como JSON (`Content-Type: text/plain`) |
| 409 | Dato duplicado (email de usuario, nombre de categoría), con `errores` en el campo repetido |
| 413 | Archivo adjunto demasiado grande |
| 422 | Regla de negocio (p. ej. resolver sin documentar la solución, transición de estado no permitida) |
| 429 | Límite de peticiones por IP superado, o cuenta bloqueada por intentos fallidos (con `Retry-After`) |
| 500 | Error inesperado: se registra en el log y el cliente recibe un mensaje genérico (sin detalles internos) |
| 502 | Falló un servicio externo (Gemini, correo) |

## Errores de seguridad

| Código | Cuándo | Cuerpo |
|---|---|---|
| 401 | Sin token, token alterado, vencido, de una sesión cerrada, o un refresh token usado como access token | `{ "status": 401, "error": "Unauthorized", "mensaje": "Token ausente, inválido o vencido...", ... }` |
| 403 | Token válido pero el rol no tiene permiso (p. ej. TECNICO → dashboard) | `{ "status": 403, "error": "Forbidden", "mensaje": "No tienes permisos...", ... }` |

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
| 16 | Integración con Angular: CORS global con orígenes explícitos (`CORS_ORIGINS`) y `.cors()` para el preflight, DTOs en vez de entidades, un único formato de error, 201/204/404/405/415, contrato en Swagger | `config/CorsConfig.java`, `security/SecurityConfig.java`, `common/RespuestaError.java`, `categorias/dto/CategoriaResponse.java`, test `IntegracionFrontendTest` |

## Integración con el frontend (Semana 16)

Angular (`http://localhost:4200`) y la API (`http://localhost:8080`) son **orígenes distintos**,
así que el navegador aplica CORS: antes de cada petición con token manda un preflight `OPTIONS`
(sin token). `SecurityConfig` lo deja pasar con `.cors(Customizer.withDefaults())` y `CorsConfig`
responde con `Access-Control-Allow-Origin` solo si el origen está en `CORS_ORIGINS`.

Diagnóstico rápido (DevTools › Network + log del backend):

| Síntoma en el navegador | Causa probable en este proyecto | Solución |
|---|---|---|
| `blocked by CORS policy` | El frontend corre en otro origen (otro puerto o el dominio de producción) | Agregarlo a `CORS_ORIGINS` y reiniciar el backend |
| Status `0` / `ERR_CONNECTION_REFUSED` ("No hay conexión con el servidor") | Backend apagado o `apiUrl` errada | Levantar el backend; revisar `src/environments/environment.ts` |
| `401` en todo | Sin token, token vencido o `JWT_SECRET` cambió al reiniciar | Volver a iniciar sesión; fijar `JWT_SECRET` en el `.env` |
| `403` | El rol no alcanza (TECNICO → dashboard) | Es lo esperado; el frontend lleva a `/prohibido` |
| `404` | Ruta mal escrita o sin el prefijo `/api` | Comparar con `@RequestMapping` o con Swagger |
| `400` con `errores` | El JSON no cumple el DTO (nombres o formato distinto) | Usar los mismos nombres que el DTO; fechas en ISO (`AAAA-MM-DD`) |
| `415` | Se envió `JSON.stringify(obj)` (viaja como `text/plain`) | Pasar el objeto a `http.post(url, obj)` |
| `500` | Excepción no prevista | Leer el log del backend (el cliente solo ve un mensaje genérico) |

- Contrato de la API: Swagger UI en `http://localhost:8080/swagger-ui.html` (JSON en `/v3/api-docs`).
- Postman: carpeta **6. Integración frontend-backend (Semana 16)** de `docs/SmartHelp.postman_collection.json`.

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
  frecuencia — `GeminiClient` reintenta 3 veces con backoff antes de rendirse
  (también si no responde: 5 s para conectar y 30 s para responder).
- Las llamadas a Gemini se hacen **fuera de toda transacción**: leer, llamar a la IA
  y guardar son pasos separados, para no tener conexiones de la base ocupadas
  mientras la IA responde.
- La API key viaja en la cabecera `x-goog-api-key` (no en la URL, que aparece en los logs de error).
- Si Gemini no devuelve texto (p. ej. bloqueo por seguridad), no se guarda ningún mensaje vacío.
- Se usa `gemini-flash-lite-latest` por defecto. Cambiable con `GEMINI_MODEL`.
- Si el análisis falla, el ticket sigue siendo 100% utilizable de forma
  manual — el análisis solo queda pendiente.
- La IA nunca finge haber visto una imagen adjunta: el prompt le aclara que
  solo recibe texto.
