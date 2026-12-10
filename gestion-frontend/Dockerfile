# Etapa 1: compila Angular. Node y node_modules no llegan a la imagen final.
FROM node:24-alpine AS compilacion
WORKDIR /compilacion
ENV NG_CLI_ANALYTICS=false

# Primero solo los package*.json: mientras no cambien, Docker reutiliza la capa de npm ci.
COPY package.json package-lock.json ./
RUN npm ci

COPY . .
RUN npm run build

# Etapa 2: nginx sirve los archivos compilados y reenvía /api al backend.
FROM nginx:stable-alpine
COPY nginx.conf /etc/nginx/conf.d/default.conf
COPY --from=compilacion /compilacion/dist/gestion-frontend/browser /usr/share/nginx/html
EXPOSE 80
