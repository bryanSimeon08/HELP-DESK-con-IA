# SmartHelp — Frontend (React)

SPA en **React 19 + TypeScript + Vite** que consume la API de `backend/helpdesk-ai-backend`.

## Requisitos

- Node.js 20 o superior
- Backend corriendo en `http://localhost:8080`

## Uso

```bash
npm install
npm run dev      # http://localhost:4200 (puerto permitido por el CORS del backend)
npm run build    # genera dist/
```

Para apuntar a otro backend, crea `.env.local` con:

```
VITE_API_URL=https://mi-servidor/api
```

## Estructura

| Carpeta | Contenido |
| --- | --- |
| `src/api` | Cliente HTTP (axios con interceptor `Authorization: Bearer`), servicios por recurso, tipos y WebSocket STOMP |
| `src/auth` | `AuthContext` (token JWT, rol y email en `localStorage`) y guards de rutas (`RequireAuth`, `RequireAdmin`, `GuestOnly`) |
| `src/components` | Navbar, logo, badges/KPIs y el chat en vivo compartido |
| `src/pages` | Landing, login, crear ticket, seguimiento, bandeja, detalle, dashboard y equipo |
| `src/styles` | Tema Bootstrap y estilos de la app |
