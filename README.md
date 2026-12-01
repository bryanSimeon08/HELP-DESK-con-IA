# SmartHelp — Mesa de ayuda con IA

Sistema web de gestión de incidencias para una institución o empresa:

- **Solicitantes** (sin cuenta): reportan una incidencia, reciben un código de seguimiento por correo
  y conversan en vivo con la IA y luego con el técnico.
- **Técnicos y administradores**: bandeja con filtros, SLA, chat en vivo, adjuntos, dashboard,
  gestión del equipo y categorías.
- **IA (Google Gemini)**: clasifica cada ticket (categoría, prioridad, resumen) y responde mientras
  ningún técnico lo atiende.

| Carpeta | Qué hay |
|---|---|
| [`backend/helpdesk-ai-backend`](backend/helpdesk-ai-backend/README.md) | API REST + WebSocket en Spring Boot 4 (Java 17), PostgreSQL, JWT, Flyway |
| [`frontend/helpdesk-ai-frontend`](frontend/helpdesk-ai-frontend/README.md) | Angular 22 (signals, formularios reactivos, interceptores) |
| `database/` | Scripts de PowerShell para la base de **desarrollo** en Windows |
| `deploy/` | Caddyfile para HTTPS automático |
| `docs/` | Colección de Postman |
| `docker-compose.yml`, `.env.example` | Despliegue completo con Docker |
| `.github/workflows/ci.yml` | Integración continua (pruebas + imágenes de Docker) |

Para **desarrollar** (sin Docker) sigue los README del backend y del frontend.

## Desplegar con Docker

Esto es para el **servidor** donde la empresa usará el sistema; para desarrollar no hace falta
Docker. Recomendado: un servidor o máquina virtual Linux (p. ej. Ubuntu 24.04) con Docker Engine y
Docker Compose v2 (`curl -fsSL https://get.docker.com | sh`). Docker Desktop en Windows necesita
WSL 2 funcionando; si no arranca en tu PC, no afecta al desarrollo: las imágenes también se
construyen y verifican en GitHub Actions (CI).

1. Crea tu configuración a partir del ejemplo y complétala:

   ```bash
   cp .env.example .env
   ```

   Como mínimo: `POSTGRES_PASSWORD`, `JWT_SECRET` (`openssl rand -base64 32`), `ADMIN_EMAIL` y
   `ADMIN_PASSWORD`. Para que la IA y los correos funcionen: `GEMINI_API_KEY`, `MAIL_USERNAME` y
   `MAIL_PASSWORD`. Para la política de privacidad: las variables `PRIVACIDAD_*`.

2. Construye y levanta todo:

   ```bash
   docker compose up -d --build
   ```

3. Abre `URL_PUBLICA` (por defecto `http://localhost:8088`) e ingresa con `ADMIN_EMAIL` /
   `ADMIN_PASSWORD`. Después del primer arranque puedes borrar `ADMIN_PASSWORD` del `.env`.

Qué levanta:

| Servicio | Imagen | Función |
|---|---|---|
| `db` | `postgres:17-alpine` | Base de datos (volumen `datos-postgres`, no se publica fuera de Docker) |
| `backend` | `backend/helpdesk-ai-backend/Dockerfile` | Spring Boot. Flyway crea o actualiza el esquema al arrancar. Usuario sin privilegios |
| `frontend` | `frontend/helpdesk-ai-frontend/Dockerfile` | nginx: sirve Angular y reenvía `/api`, `/ws` y `/archivos` al backend. Cabeceras de seguridad (CSP, X-Frame-Options...) |
| `respaldo` | `postgres:17-alpine` | Respaldo diario de la base y de los adjuntos en `./respaldos` |
| `caddy` | `caddy:2-alpine` | Solo con `--profile https`: HTTPS con certificado de Let's Encrypt |

Comandos útiles:

```bash
docker compose ps                    # estado y healthchecks
docker compose logs -f backend       # log del backend
docker compose up -d --build         # actualizar a una versión nueva (los datos se conservan)
docker compose down                  # detener (los volúmenes y los datos se conservan)
```

### HTTPS en un servidor con dominio

1. Apunta el dominio (registro DNS **A**) a la IP del servidor y abre los puertos 80 y 443.
2. En el `.env`: `DOMINIO=soporte.miempresa.com` y `URL_PUBLICA=https://soporte.miempresa.com`.
3. Levanta con el perfil `https`:

   ```bash
   docker compose --profile https up -d --build
   ```

Caddy obtiene y renueva solo el certificado, redirige HTTP → HTTPS y agrega HSTS
(`deploy/Caddyfile`). nginx sigue escuchando en `127.0.0.1:8088` solo para diagnóstico local.

En una **intranet sin dominio** (sin HTTPS) puedes publicar nginx directamente con
`PUBLICAR_HTTP=80` y `URL_PUBLICA=http://<ip-del-servidor>`; las contraseñas viajarían sin cifrar,
así que úsalo solo dentro de una red de confianza.

### Respaldos y restauración

Cada día quedan en `./respaldos` dos archivos: `helpdesk-AAAAMMDD-HHMM.sql.gz` (la base) y
`adjuntos-AAAAMMDD-HHMM.tar.gz` (los archivos subidos). Se borran los de más de `DIAS_RESPALDO` días.
**Copia esa carpeta fuera del servidor** (otro disco, almacenamiento en la nube).

Restaurar en una instalación vacía:

```bash
docker compose up -d db
gunzip -c respaldos/helpdesk-20261201-0300.sql.gz | docker compose exec -T db psql -U helpdesk -d helpdesk
docker compose run --rm -v "$PWD/respaldos:/r" --entrypoint sh backend -c "tar xzf /r/adjuntos-20261201-0300.tar.gz -C /app/adjuntos"
docker compose up -d
```

### Esquema de la base (Flyway)

Las migraciones están en `backend/helpdesk-ai-backend/src/main/resources/db/migration`
(`V1__esquema_inicial.sql`, `V2__...`). El backend las aplica solo al arrancar. Para cambiar el
esquema se agrega un archivo nuevo (`V5__descripcion.sql`); **nunca se edita uno ya aplicado**.

## Integración continua

`.github/workflows/ci.yml` corre en cada push a `main` y en cada pull request: pruebas del backend
(JUnit + MockMvc sobre H2), pruebas y build del frontend (Vitest + `ng build`) y la construcción de
las dos imágenes de Docker.

## Seguridad y privacidad (resumen)

- JWT de 15 minutos + refresh token de 7 días ligados a una **sesión revocable** (salir, cambiar la
  contraseña o desactivar un usuario corta el acceso al instante).
- Contraseñas con BCrypt; bloqueo de 15 minutos tras 5 intentos fallidos; límite de peticiones por IP
  en login, "olvidé mi contraseña" y en las rutas públicas.
- Recuperación de contraseña por correo con enlace de un solo uso (solo se guarda su hash).
- Consentimiento informado y política de privacidad (**Ley 29733**), con anonimización automática de
  los datos del solicitante al vencer el plazo de conservación.
- En Docker: base y backend sin puertos públicos, contenedores sin root, CSP y demás cabeceras en nginx,
  HTTPS con HSTS mediante Caddy.
