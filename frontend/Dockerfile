# syntax=docker/dockerfile:1

# Build stage: install exact dependencies from the lockfile and build for production.
FROM node:26-alpine AS build
WORKDIR /app
COPY package.json package-lock.json ./
RUN --mount=type=cache,target=/root/.npm npm ci
COPY . .
RUN npm run build

# Runtime stage: nginx serves the static build and proxies /api to the backend,
# so the browser sees a single origin and no CORS is needed (ADR 0008).
FROM nginx:1.31-alpine
# The nginx entrypoint renders templates with envsubst; BACKEND_URL is configurable.
ENV BACKEND_URL=http://backend:8080
COPY nginx/default.conf.template /etc/nginx/templates/default.conf.template
COPY --from=build /app/dist/frontend/browser /usr/share/nginx/html
EXPOSE 80
