# Etape 1 : build Angular (Angular 22 exige Node ^22.22 / ^24.15 / >=26 : node:20 n'est plus supporté)
FROM node:22 AS build
WORKDIR /app
COPY package.json package-lock.json ./
RUN npm ci
COPY . .
RUN npm run build

# Etape 2 : service statique + reverse proxy vers la Gateway
FROM nginx:alpine
COPY nginx.conf /etc/nginx/conf.d/default.conf
COPY --from=build /app/dist/foodexpress-app/browser /usr/share/nginx/html
EXPOSE 80
