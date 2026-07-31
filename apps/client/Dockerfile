FROM node:20-bookworm-slim AS build
WORKDIR /app
COPY package*.json tsconfig.base.json ./
COPY apps/client/package.json apps/client/
RUN npm ci
COPY apps/client apps/client
RUN npm run build -w @subsave/client
FROM nginx:1.27-alpine
COPY apps/client/nginx.conf /etc/nginx/conf.d/default.conf
COPY --from=build /app/apps/client/dist /usr/share/nginx/html
EXPOSE 80
HEALTHCHECK CMD wget -q -O - http://localhost/ >/dev/null || exit 1
