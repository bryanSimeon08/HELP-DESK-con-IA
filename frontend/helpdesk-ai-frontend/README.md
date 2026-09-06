# SmartHelp — Frontend (Angular)

Interfaz web del sistema de gestión de incidencias: landing pública, flujo de
invitado (crear ticket / seguimiento con chat en vivo) y panel de staff
(bandeja, detalle de ticket, dashboard, gestión de equipo).

## Requisitos

- Node.js 24+ (esta versión de Angular CLI no funciona con Node 20)
- El **backend debe estar corriendo en `http://localhost:8080`** antes de usar el frontend en desarrollo (ver `../backend/helpdesk-ai-backend/README.md`)

## Instalación y arranque

```bash
npm install
npm start
```

Esto ejecuta `ng serve`. La aplicación queda en `http://localhost:4200/` y
se recarga automáticamente al modificar el código fuente.

## Usuarios de prueba (staff)

```
admin@helpdeskai.com     / Admin123!   (rol ADMIN)
tecnico@helpdeskai.com   / Tecnico123! (rol TECNICO)
```

## Build de producción

```bash
npm run build
```

Genera los artefactos optimizados en `dist/helpdesk-ai-frontend/`.

## Notas

- La URL de la API está configurada en `src/environments/environment.ts`
  (desarrollo, apunta a `http://localhost:8080/api`) y
  `environment.production.ts` (producción, usa una ruta relativa `/api` —
  pensada para un despliegue donde frontend y backend comparten dominio, o
  hay un proxy reverso configurado).
- El chat y los adjuntos en tiempo real usan WebSocket (`@stomp/stompjs` +
  `sockjs-client`) contra `/ws` en el backend — no necesitan configuración
  adicional si el backend ya está corriendo.
