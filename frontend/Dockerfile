# ---------------------------------------------------------------
# Frontend EduManager (Angular) : image en deux étapes
#  1. compilation de l'application avec Node.js
#  2. service des fichiers statiques avec Nginx
# ---------------------------------------------------------------
FROM node:22-alpine AS compilation
WORKDIR /app
# Dépendances d'abord : cette couche reste en cache tant que package-lock.json ne change pas
COPY package.json package-lock.json ./
RUN npm ci --no-audit --no-fund
COPY . .
RUN npx ng build --configuration production

FROM nginx:1.27-alpine
COPY nginx.conf /etc/nginx/conf.d/default.conf
COPY securite.conf /etc/nginx/securite.conf
COPY --from=compilation /app/dist/frontend/browser /usr/share/nginx/html
EXPOSE 80
