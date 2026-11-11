# 构建阶段：Node 20
FROM node:20-alpine AS build
WORKDIR /build

COPY package*.json ./
RUN npm ci --registry=https://registry.npmmirror.com

COPY . .
RUN npm run build

# 运行阶段：Nginx 托管静态资源 + 反代后端
FROM nginx:1.27-alpine
COPY --from=build /build/dist /usr/share/nginx/html
COPY nginx.conf /etc/nginx/conf.d/default.conf

EXPOSE 80
