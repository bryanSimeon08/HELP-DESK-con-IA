# Imagen del frontend: compila Angular y lo sirve con nginx (que además reenvía /api, /ws y
# /archivos al contenedor "backend"). Ver docker-compose.yml en la raíz del repositorio.

# ---------- 1. Compilación ----------
FROM node:24-alpine AS compilacion
WORKDIR /app
COPY package.json package-lock.json ./
RUN npm ci --no-audit --no-fund
COPY . .
# Configuración "production": apiUrl relativa (/api) y archivos con hash.
RUN npx ng build

# ---------- 2. Servidor web ----------
FROM nginx:1.29-alpine
COPY nginx/default.conf /etc/nginx/conf.d/default.conf
COPY --from=compilacion /app/dist/helpdesk-ai-frontend/browser /usr/share/nginx/html
EXPOSE 80
HEALTHCHECK --interval=30s --timeout=5s --retries=3 CMD wget -q -O /dev/null http://127.0.0.1/ || exit 1
