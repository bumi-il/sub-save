FROM node:20-bookworm-slim AS build
WORKDIR /app
COPY package*.json tsconfig.base.json ./
COPY packages/shared/package.json packages/shared/
COPY apps/server/package.json apps/server/
RUN npm ci
COPY packages/shared packages/shared
COPY apps/server apps/server
RUN npm run build -w @subsave/shared && npm run build -w @subsave/server
ENV NODE_ENV=production
EXPOSE 3000
CMD ["node","apps/server/dist/index.js"]
