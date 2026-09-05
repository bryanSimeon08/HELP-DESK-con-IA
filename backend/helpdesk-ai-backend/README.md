# HelpDesk AI — Backend (Spring Boot)

API REST del sistema de gestión de incidencias. Conectado a PostgreSQL (Supabase)
vía el **connection pooler** (Supavisor, modo transaction, puerto 6543) — la
conexión directa (`db.*.supabase.co`) no funciona en redes sin IPv6.

## Requisitos

- Java 17+ (probado con Java 20)
- No hace falta tener Maven instalado: el proyecto incluye el Maven Wrapper (`mvnw` / `mvnw.cmd`)

## Variables de entorno necesarias

| Variable | Descripción | Ejemplo |
|---|---|---|
| `DB_URL` | JDBC URL al pooler de Supabase (**debe** incluir `?prepareThreshold=0`) | `jdbc:postgresql://aws-0-us-west-2.pooler.supabase.com:6543/postgres?prepareThreshold=0` |
| `DB_USER` | Usuario del pooler (formato `postgres.<project_ref>`) | `postgres.jqpxcdcrwxduzwdhqfjh` |
| `DB_PASSWORD` | Contraseña de la base de datos | (la generada en Supabase) |
| `JWT_SECRET` | Secreto para firmar los JWT (mínimo 32 caracteres) | cualquier string largo y aleatorio |
| `GEMINI_API_KEY` | API key de Gemini (Google AI Studio) para el motor de IA | — |
| `GEMINI_MODEL` | Modelo de Gemini a usar (opcional) | `gemini-flash-lite-latest` (default) |

Si no se definen, `application.yml` usa valores por defecto de desarrollo
(`DB_PASSWORD` queda vacío a propósito — hay que definirlo siempre).

## Levantar el proyecto (PowerShell)

```powershell
$env:DB_URL = 'jdbc:postgresql://aws-0-us-west-2.pooler.supabase.com:6543/postgres?prepareThreshold=0'
$env:DB_USER = 'postgres.jqpxcdcrwxduzwdhqfjh'
$env:DB_PASSWORD = 'TU_PASSWORD_AQUI'
$env:JWT_SECRET = 'una-clave-larga-y-aleatoria-de-al-menos-32-caracteres'
.\mvnw.cmd spring-boot:run
```

La API queda en `http://localhost:8080`. Swagger UI: `http://localhost:8080/swagger-ui/index.html`.

## Usuario de prueba

```
email: admin@helpdeskai.com
password: Admin123!
```

(Rota esta contraseña antes de producción — ver `POST /api/auth/login`.)

## Endpoints principales

| Método | Ruta | Acceso | Descripción |
|---|---|---|---|
| POST | `/api/tickets` | Público | Crear ticket como invitado |
| GET | `/api/tickets/seguimiento/{codigo}` | Público | Consultar estado por código de seguimiento |
| POST | `/api/auth/login` | Público | Login de técnico/administrador → JWT |
| GET | `/api/tickets` | JWT | Bandeja de tickets |
| GET | `/api/tickets/{id}` | JWT | Detalle de un ticket |
| PUT | `/api/tickets/{id}/asignar` | JWT | Asignar técnico |
| PUT | `/api/tickets/{id}/estado` | JWT | Cambiar estado (exige `comentarioSolucion` si es RESUELTO/CERRADO) |
| POST | `/api/tickets/{id}/comentarios` | JWT | Comentar un ticket |
| GET | `/api/categorias` | Público (GET) | Listar categorías |
| GET | `/api/tickets/{id}/analisis-ia` | JWT | Ver la sugerencia de la IA para el ticket |
| POST | `/api/tickets/{id}/analizar-ia` | JWT | Re-disparar el análisis manualmente |
| PUT | `/api/tickets/{id}/analisis-ia/feedback` | JWT | Técnico marca `ACEPTADO` o `CORREGIDO` |

## Motor de IA (Gemini)

Al crear un ticket, un listener (`IaEventListener`, disparado `AFTER_COMMIT` para no
leer un ticket que aún no existe en la BD) llama a Gemini con un prompt estructurado
y `responseSchema` — la IA nunca "conversa", solo devuelve JSON:
`{ categoria, prioridad, resumen, confianza }`. Ese resultado se guarda en
`analisis_ia` y además actualiza el ticket (prioridad siempre, categoría solo si el
solicitante no eligió una). El técnico puede luego marcar la sugerencia como
`ACEPTADO` o `CORREGIDO` — eso es lo que alimentará el indicador de "efectividad de
la IA" en el dashboard.

Notas encontradas en la práctica:
- Los modelos "flash" de Gemini devuelven **503 (alta demanda)** con cierta
  frecuencia — `GeminiClient` reintenta 3 veces con backoff antes de rendirse.
- Se usa `gemini-flash-lite-latest` por defecto (rápido, barato, suficiente para
  clasificación). Cambiable con `GEMINI_MODEL`.
- Si el análisis falla (Gemini caído, cuota agotada), el ticket sigue siendo
  100% utilizable de forma manual — el análisis solo queda pendiente.

## Pendiente (próximas fases)

- Endpoints de dashboard (KPIs, SLA, efectividad de la IA)
- Subida de adjuntos a Supabase Storage
- WebSocket para notificaciones en tiempo real
- Gestión de usuarios/técnicos (CRUD) para el administrador
- Detección de tickets duplicados/similares (embeddings)
