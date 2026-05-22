FROM node:24-bookworm-slim

WORKDIR /app

COPY package*.json ./
RUN npm ci

COPY . .

EXPOSE 10011

CMD ["npm", "run", "serve", "--", "--host", "0.0.0.0"]
