# Multi-stage Production Dockerfile for Angular 22.3 Storefront SSR (Node 24 LTS, Non-Root)
FROM node:24-alpine AS builder
WORKDIR /workspace

COPY package.json package-lock.json ./
RUN npm ci

COPY . .
ENV NX_DAEMON=false
RUN npx nx build storefront --configuration=production

FROM node:24-alpine AS runtime
WORKDIR /app

RUN addgroup -S appgroup && adduser -S appuser -G appgroup \
    && apk add --no-cache wget

COPY --from=builder --chown=appuser:appgroup /workspace/dist/apps/storefront ./dist/apps/storefront
COPY --from=builder --chown=appuser:appgroup /workspace/node_modules ./node_modules

ENV NODE_ENV=production
ENV PORT=4000
USER appuser
EXPOSE 4000

HEALTHCHECK --interval=30s --timeout=5s --start-period=20s --retries=3 \
  CMD wget -qO- http://127.0.0.1:4000/robots.txt >/dev/null || exit 1

CMD ["node", "dist/apps/storefront/server/server.mjs"]