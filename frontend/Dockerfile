# 前端Dockerfile
# 构建阶段
FROM node:24-alpine AS builder

# 启用 corepack（Node 24 自带），pnpm 版本由 package.json 的 packageManager 字段决定
RUN corepack enable

# 设置工作目录
WORKDIR /app

# 复制包管理文件（仅复制 lock 文件以利用 Docker 层缓存）
COPY package.json pnpm-lock.yaml ./

# 安装依赖（frozen-lockfile 严格按 lock 文件安装，比 install 更稳定可复现）
RUN pnpm install --frozen-lockfile

# 复制源代码（.dockerignore 已排除 node_modules/dist 等无关文件）
COPY . .

# 构建应用
RUN pnpm run build

# 运行阶段
FROM nginx:1.28.2-alpine

# 设置时区
ENV TZ=Asia/Shanghai
RUN ln -snf /usr/share/zoneinfo/$TZ /etc/localtime && echo $TZ > /etc/timezone

# 复制nginx配置文件
COPY nginx.conf /etc/nginx/nginx.conf

# 从构建阶段复制构建结果
COPY --from=builder /app/dist /usr/share/nginx/html

# 暴露端口
EXPOSE 80

# 启动nginx
CMD ["nginx", "-g", "daemon off;"]
