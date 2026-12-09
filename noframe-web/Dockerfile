FROM node:22-alpine AS build
ARG PRERENDER=false
ARG PRERENDER_API=http://host.docker.internal:8080
WORKDIR /app
COPY package.json package-lock.json ./
RUN npm ci --no-audit --no-fund
COPY . .
RUN npm run build
RUN if [ "$PRERENDER" = "true" ]; then \
      apk add --no-cache chromium nss freetype harfbuzz ca-certificates ttf-freefont && \
      CHROME_PATH="$(command -v chromium || command -v chromium-browser)" \
      PRERENDER_API="$PRERENDER_API" npm run prerender; \
    fi

FROM nginx:1.27-alpine
COPY nginx.conf /etc/nginx/conf.d/default.conf
COPY --from=build /app/dist /usr/share/nginx/html
EXPOSE 80
