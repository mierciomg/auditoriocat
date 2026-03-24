# =========================
# BUILD (Node - Debian/glibc)
# =========================
FROM node:20-bookworm-slim AS build
WORKDIR /app

# Copia descritores primeiro para cache de dependências
COPY package.json ./

# Instala deps no Linux (gera node_modules corretos, incluindo lightningcss .node)
RUN npm install --include=optional \
 && npm rebuild esbuild lightningcss --foreground-scripts

# Agora copia o restante do projeto
COPY . .

# Build Angular
RUN npm run build

# =========================
# RUNTIME (Nginx)
# =========================
FROM nginx:alpine
RUN rm /etc/nginx/conf.d/default.conf
COPY nginx.conf /etc/nginx/conf.d/default.conf

# ✅ Angular real está em dist/web/browser
COPY --from=build /app/dist/web/browser /usr/share/nginx/html

EXPOSE 80
CMD ["nginx", "-g", "daemon off;"]
