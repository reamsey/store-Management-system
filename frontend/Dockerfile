# Build from frontend directory:
# docker build --build-arg APP_NAME=store-owner-portal -t store-saas/store-owner-portal .
FROM node:22-alpine AS build
WORKDIR /app

COPY package.json package-lock.json ./
RUN npm ci

COPY . .
ARG APP_NAME=store-owner-portal
RUN npx ng build "${APP_NAME}"

FROM nginx:1.27-alpine
ARG APP_NAME=store-owner-portal
COPY nginx.conf /etc/nginx/conf.d/default.conf
COPY --from=build /app/dist/${APP_NAME}/browser /usr/share/nginx/html
EXPOSE 80
CMD ["nginx", "-g", "daemon off;"]
