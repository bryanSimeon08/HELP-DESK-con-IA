# SmartHelp — Frontend (Angular 22)

Interfaz web del sistema de gestión de incidencias: inicio público, flujo del solicitante
(crear ticket con consentimiento de privacidad y seguimiento con chat en vivo), recuperación de
contraseña y panel del personal (bandeja, detalle de ticket, dashboard, equipo con edición de
cuentas, categorías y "Mi cuenta" con cambio de contraseña).

## Requisitos

- Node.js 24+ (esta versión de Angular CLI no funciona con Node 20)
- El **backend debe estar corriendo en `http://localhost:8080`** (ver `../../backend/helpdesk-ai-backend/README.md`)

## Comandos

```bash
npm install
npm start          # ng serve → http://localhost:4200 (recarga sola al guardar)
npm test           # pruebas unitarias (Vitest): validadores, guards, interceptores, sesión y formularios
npm run build      # build de producción en dist/helpdesk-ai-frontend/
```

## Usuarios de prueba (personal)

```
admin@helpdeskai.com     / Admin123!   (rol ADMIN)
tecnico@helpdeskai.com   / Tecnico123! (rol TECNICO)
```

## Estructura

```
src/
├── scss/                       Parciales SASS: _variables.scss (colores, mapas) y _mixins.scss
├── styles.scss                 Tema de Bootstrap con nuestras variables + clases globales
├── environments/               URL de la API (desarrollo / producción)
└── app/
    ├── app.routes.ts           Rutas lazy con títulos, guards por rol, 403 y 404
    ├── app.config.ts           Router (withComponentInputBinding) + HttpClient con interceptores
    ├── core/
    │   ├── models/             Interfaces espejo de los DTO de Spring Boot
    │   ├── services/           HttpClient tipado (tickets, adjuntos, usuarios...), sesión JWT, WebSocket
    │   ├── interceptors/       carga → auth (Bearer) → error (401: renueva el token, 403: /prohibido)
    │   ├── guards/             authGuard, rolGuard (data.roles), invitadoGuard
    │   ├── validators/         Validadores propios (celular, código, contraseña, campos iguales)
    │   └── utils/              Mensajes de error y errores del servidor → campos del formulario
    ├── shared/                 Componentes reutilizables (panel, alerta, chat, estrellas, buscador...)
    └── features/               Páginas: publico/, auth/, tickets/, admin/, cuenta/, errores/
```

## Temas del curso (semanas 11 a 16) en el código

| Semana | Tema | Dónde |
|---|---|---|
| 11 | Angular: componentes standalone, interpolación, `[propiedad]`, `(evento)`, signals, `computed`, `@if` / `@for` con `track` / `@switch`, componente reutilizable con `input()` | `shared/estado-badge` (`@switch`), `shared/prioridad-chip`, `shared/kpi-card`, `features/tickets/bandeja` (`@for`, `computed`) |
| 11 | SASS: variables, anidamiento, parciales con `@use`, mixins, funciones (`rem()`), mapas y `@each`, `@extend`, módulos `sass:list` / `sass:math` / `sass:color`, BEM, tema de Bootstrap | `src/scss/_variables.scss`, `src/scss/_mixins.scss`, `styles.scss`, `estado-badge.scss`, `chat-hilo.scss`, `navbar.scss` |
| 12 | Rutas: lazy loading (`loadComponent`), rutas hijas, parámetros como `input()` (`:id`, `?codigo=`, `?volver=`), `title` fijo y dinámico (`ResolveFn`, `TitleStrategy`), guards por sesión y por rol, 404 (`**`) y `/prohibido` | `app.routes.ts`, `app.config.ts`, `core/titulo-pagina.ts`, `core/guards/guards.ts`, `features/errores/*` |
| 12 | Comunicación entre componentes: `input()` / `input.required()`, `output()`, `model()`, `viewChild()`, `ng-content` (con `select`), servicio compartido con signals | `shared/panel` (ng-content), `shared/estrellas` (model), `shared/chat/chat-entrada` (output + `limpiar()` vía viewChild), `shared/buscador`, `features/publico/seguimiento/calificacion.ts`, `core/services/auth.service.ts` |
| 13 | Formularios reactivos: `FormBuilder`, `Validators`, validadores propios y de grupo, validación condicional, `markAllAsTouched`, error bajo cada campo solo si fue tocado | `features/publico/crear-ticket`, `features/admin/equipo`, `features/tickets/detalle-ticket`, `core/validators/validadores.ts`, `shared/campo-error` |
| 13 | Errores del backend en el formulario: cada clave de `errores` (400/409) se marca en su campo con `setErrors({ servidor })` | `core/utils/errores-formulario.ts`, `core/utils/mensaje-error.ts` (backend: `GlobalExceptionHandler`, DTO con `@Valid`) |
| 14 | `HttpClient` tipado en servicios, URL en `environment`, interceptores funcionales (Bearer, carga, 401 → renueva el token, 403 → `/prohibido`), sesión en `sessionStorage` | `core/services/*`, `core/interceptors/interceptores.ts`, `core/services/auth.service.ts`, `src/environments/*` |
| 14 | `httpResource` con los 4 estados (cargando, error con "Reintentar", vacío, datos) y "Mi cuenta" con `GET /api/perfil` | `features/tickets/bandeja`, `features/admin/dashboard`, `equipo`, `categorias`, `features/cuenta/mi-cuenta` |
| 16 | Integración con Spring Boot: `apiUrl` por entorno (`fileReplacements` en el build de producción), interfaces con los mismos nombres que los DTO, `subscribe` con `next` y `error`, interceptores registrados con `withInterceptors`, un mensaje por cada código (0, 400, 401, 403, 404, 500) en vez de una pantalla en blanco | `src/environments/*`, `angular.json`, `core/models/*`, `core/interceptors/interceptores.ts` (+ `.spec.ts`), `core/utils/mensaje-error.ts` (+ `.spec.ts`) |

## Notas

- La URL de la API está en `src/environments/environment.ts` (desarrollo: `http://localhost:8080/api`)
  y `environment.production.ts` (producción: ruta relativa `/api`, para un despliegue donde frontend
  y backend comparten dominio o hay un proxy reverso). `ng build` reemplaza uno por otro gracias a
  `fileReplacements` en `angular.json`.
- Si el navegador muestra `blocked by CORS policy`, el origen del frontend no está en `CORS_ORIGINS`
  del backend. Ver la tabla de diagnóstico en `backend/helpdesk-ai-backend/README.md`.
- El chat, los adjuntos y el estado del ticket llegan en vivo por WebSocket (`@stomp/stompjs` +
  `sockjs-client`) desde `/ws`. Si la conexión se corta, se reconecta sola, se vuelve a suscribir y
  recarga lo que llegó mientras tanto.
- El access token dura 15 minutos: cuando vence, `errorInterceptor` pide uno nuevo con el refresh
  token y repite la petición. Si el refresh también venció, cierra la sesión y lleva al login.
