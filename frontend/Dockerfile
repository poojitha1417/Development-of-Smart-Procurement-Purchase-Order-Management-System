# ==============================================================================
# Procura Frontend - Production Multi-Stage Dockerfile
# React + Vite / Nginx Alpine
# ==============================================================================

# Stage 1: Production Bundle Builder
FROM node:20-alpine AS builder
WORKDIR /app

# Install dependencies (utilize layer caching)
COPY package.json ./
RUN npm install

# Build production assets
COPY . .
ENV VITE_API_BASE_URL=/api
RUN npm run build

# Stage 2: High-Performance Nginx Web Server
FROM nginx:1.27-alpine
WORKDIR /usr/share/nginx/html

# Clean default Nginx assets
RUN rm -rf ./*

# Copy built artifacts from builder stage
COPY --from=builder /app/dist .

# Copy production Nginx server configuration
COPY nginx.conf /etc/nginx/conf.d/default.conf

# Web port
EXPOSE 80

# Health check
HEALTHCHECK --interval=30s --timeout=5s --start-period=10s --retries=3 \
  CMD wget --no-verbose --tries=1 --spider http://localhost/ || exit 1

CMD ["nginx", "-g", "daemon off;"]
