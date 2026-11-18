# SmartHelp — Frontend (Angular 22)

Interfaz web del sistema de gestión de incidencias: inicio público, flujo del solicitante
(crear ticket y seguimiento con chat en vivo) y panel del personal (bandeja, detalle de ticket,
dashboard, equipo, categorías y "Mi cuenta").

## Requisitos

- Node.js 24+ (esta versión de Angular CLI no funciona con Node 20)
- El **backend debe estar corriendo en `http://localhost:8080`** (ver `../../backend/helpdesk-ai-backend/README.md`)

## Comandos

```bash
npm install
npm start          # ng serve → http://localhost:4200 (recarga sola al guardar)
npm test           # pruebas unitarias (Vitest): validadores, errores de formulario y guards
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

## Temas del curso (semanas 11 a 14) en el código

| Semana | Tema | Dónde |
|---|---|---|
| 11 | Formularios reactivos: `FormBuilder`, `Validators`, validadores propios y de grupo, `markAllAsTouched`, mostrar errores solo si el campo fue tocado | `features/publico/crear-ticket`, `features/admin/equipo` (contraseña + confirmación), `core/validators/validadores.ts`, `shared/campo-error` |
| 11 | Validación condicional (la solución es obligatoria solo al resolver o cerrar) | `features/tickets/detalle-ticket/detalle-ticket.ts` (`ajustarValidacionSolucion`) |
| 12 | Comunicación entre componentes: `input()` / `input.required()`, `output()`, `model()` (enlace en dos sentidos), `viewChild()`, `ng-content` (con `select`) | `shared/panel` (ng-content), `shared/estrellas` (model), `shared/chat/chat-entrada` (output + `limpiar()` vía viewChild), `shared/buscador` (viewChild desde la bandeja), `features/publico/seguimiento/calificacion.ts` |
| 12 | SASS: parciales con `@use`, variables, mapas, `@each`, mixins, funciones (`rem()`), `@extend`, módulos `sass:list` / `sass:math` / `sass:color`, BEM | `src/scss/*`, `styles.scss`, `estado-badge.scss`, `chat-hilo.scss`, `navbar.scss` |
| 13 | Rutas: lazy loading (`loadComponent`), rutas hijas, `title` (fijo y dinámico con `ResolveFn`), `TitleStrategy`, parámetros como `input()` (`:id`, `?codigo=`, `?volver=`), comodín `**` (404) y página 403 | `app.routes.ts`, `core/titulo-pagina.ts`, `features/errores/*` |
| 13 | Errores del backend en el formulario: cada clave de `errores` (400/409) se marca en su campo; mensajes por código HTTP | `core/utils/errores-formulario.ts`, `core/utils/mensaje-error.ts` |
| 14 | `HttpClient` tipado en servicios, interceptores funcionales, `HttpContextToken`, renovación del JWT con el refresh token | `core/services/*`, `core/interceptors/interceptores.ts`, `core/services/auth.service.ts` |
| 14 | `httpResource` con los 4 estados (cargando, error, vacío, datos) y `reload()` | `features/tickets/bandeja`, `features/admin/dashboard`, `equipo`, `categorias`, `features/cuenta/mi-cuenta` |
| 14 | Guards (`CanActivateFn`) por sesión y por rol, sesión en `sessionStorage` | `core/guards/guards.ts`, `core/services/auth.service.ts` |

## Notas

- La URL de la API está en `src/environments/environment.ts` (desarrollo: `http://localhost:8080/api`)
  y `environment.production.ts` (producción: ruta relativa `/api`, para un despliegue donde frontend
  y backend comparten dominio o hay un proxy reverso).
- El chat, los adjuntos y el estado del ticket llegan en vivo por WebSocket (`@stomp/stompjs` +
  `sockjs-client`) desde `/ws`. Si la conexión se corta, se reconecta sola, se vuelve a suscribir y
  recarga lo que llegó mientras tanto.
- El access token dura 15 minutos: cuando vence, `errorInterceptor` pide uno nuevo con el refresh
  token y repite la petición. Si el refresh también venció, cierra la sesión y lleva al login.
