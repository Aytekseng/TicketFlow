# --- Build: type check, lint and bundle ---
FROM node:22-alpine AS build
WORKDIR /app
COPY package*.json ./
# the npm cache is kept between builds, so packages are downloaded only once
RUN --mount=type=cache,target=/root/.npm npm ci
COPY . .
# Vite bakes these into the bundle; they are the addresses the browser uses
ARG VITE_API_BASE_URL=http://localhost:8082/api/v1
ARG VITE_KEYCLOAK_URL=http://localhost:8081
ARG VITE_KEYCLOAK_REALM=itsm_realm
ARG VITE_KEYCLOAK_CLIENT_ID=itsm_client
RUN npm run build

# --- Serve the static files with nginx ---
FROM nginx:1.27-alpine
COPY nginx.conf /etc/nginx/conf.d/default.conf
COPY --from=build /app/dist /usr/share/nginx/html
EXPOSE 80
