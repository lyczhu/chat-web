# Web聊天应用程序

基于 Spring Boot 3.5 + Vue 3 + WebSocket 的实时聊天应用，支持用户认证、联系人管理、一对一文字聊天等功能。

## 功能特性

### 核心功能
- **用户认证**：支持用户名/手机号/邮箱 + 密码登录，注册支持验证码校验
- **联系人管理**：添加、删除联系人，好友请求待确认机制
- **实时聊天**：基于 WebSocket (STOMP) 的一对一文字聊天
- **消息状态**：已发送、已送达、已读状态显示
- **消息历史**：加载最近100条历史消息，滚动加载更多
- **在线状态**：实时显示联系人在线状态
- **个人资料**：昵称、头像、性别、生日、个人简介

### 技术特性
- 前后端分离架构
- JWT 无状态认证 + 登录限流
- RESTful API 设计
- WebSocket 实时通信（SockJS + STOMP）
- Flyway 数据库版本管理
- Redis 缓存与状态管理
- Docker Compose 容器化部署

## 技术栈

### 后端
- **Java 25** (LTS)
- **Spring Boot 3.5.15**
- **Spring Security** (JWT 认证)
- **Spring WebSocket** (STOMP 协议)
- **Spring Data JPA** + Hibernate
- **Spring Data Redis** + Lettuce
- **Flyway** (数据库迁移)
- **Nimbus JOSE+JWT**
- **Maven**

### 前端
- **Vue 3** (Composition API + `<script setup>`)
- **TypeScript**
- **Element Plus** (UI 组件库)
- **Vue Router 5.x**
- **Pinia** (状态管理)
- **Axios** (HTTP 客户端)
- **SockJS + STOMP.js** (WebSocket)
- **Vite 8.x** (构建工具)

### 基础设施
- **MySQL 9.5** (数据库)
- **Redis 8.2** (缓存)
- **Docker + Docker Compose** (容器化)
- **Nginx** (前端静态资源 & 反向代理)

## 项目结构

```
chat-web/
├── .env                        # Docker 环境变量（不入库）
├── .env.example                # 环境变量模板
├── docker-compose.yml          # 服务编排（MySQL/Redis/Backend/Frontend）
├── backend/                    # 后端（独立 Maven 项目）
│   ├── pom.xml
│   ├── Dockerfile
│   └── src/main/
│       ├── java/com/lawyus/chatweb/
│       │   ├── config/         # 配置类（Security, Redis, WebMvc）
│       │   ├── controller/     # REST 控制器
│       │   ├── dto/            # 数据传输对象
│       │   ├── entity/         # JPA 实体
│       │   ├── exception/      # 异常 & 全局处理
│       │   ├── repository/     # 数据访问层
│       │   ├── security/       # JWT 过滤器、UserDetailsService
│       │   ├── service/        # 业务逻辑层
│       │   └── websocket/      # WebSocket 消息处理
│       └── resources/
│           ├── application.yml
│           └── db/migration/   # Flyway 迁移脚本
│               ├── V1__init_database.sql
│               ├── V2__add_user_profile_fields.sql
│               └── V3__seed_test_data.sql
└── frontend/                   # 前端（独立 npm 项目）
    ├── package.json
    ├── Dockerfile
    ├── nginx.conf
    └── src/
        ├── api/                # API 接口封装
        ├── components/         # 公共组件
        ├── router/             # 路由配置
        ├── stores/             # Pinia 状态管理
        ├── types/              # TypeScript 类型定义
        ├── utils/              # 工具函数（http, websocket）
        └── views/              # 页面视图
```

## 快速开始

### 环境要求
- JDK 25+
- Maven 3.9+
- Node.js 24+
- Docker & Docker Compose（推荐）
- MySQL 9.0+（本地开发）
- Redis 7.x+（本地开发）

### 方式一：Docker Compose（推荐）

```bash
# 1. 配置环境变量
cp .env.example .env
# 编辑 .env 填入实际密码和密钥

# 2. 构建后端 jar（Dockerfile 使用预构建 jar）
cd backend
mvn clean package -DskipTests
cd ..

# 3. 启动所有服务
docker compose up -d --build

# 4. 验证
curl http://localhost:8080/api/actuator/health   # 后端
curl http://localhost                             # 前端
```

> 数据库无需手动初始化——MySQL 容器首次启动时自动创建库和用户，后端启动时 Flyway 自动执行迁移脚本建表并插入种子数据。

### 方式二：本地开发

```bash
# 后端
cd backend
mvn spring-boot:run

# 前端
cd frontend
npm install
npm run dev
```

本地开发需确保 MySQL 和 Redis 已运行，且 `application.yml` 中的连接配置正确（支持环境变量覆盖）。

## 配置说明

### 环境变量（.env）

| 变量 | 说明 | 示例 |
|------|------|------|
| `MYSQL_ROOT_PASSWORD` | MySQL root 密码 | 随机字符串 |
| `DB_USERNAME` | 应用数据库用户 | `chatweb_user` |
| `DB_PASSWORD` | 应用数据库密码 | 随机字符串 |
| `REDIS_PASSWORD` | Redis 密码 | 随机字符串 |
| `JWT_SECRET` | JWT 签名密钥（≥32字节） | 随机 hex 字符串 |

### 后端配置（application.yml）

关键配置均支持环境变量覆盖：

```yaml
spring:
  datasource:
    url: ${DB_URL:jdbc:mysql://localhost:3306/chat_web_db?...}
    username: ${DB_USERNAME:chatweb_user}
    password: ${DB_PASSWORD:chatweb_password}
  flyway:
    enabled: true
    baseline-on-migrate: true
  jpa:
    hibernate:
      ddl-auto: validate    # Flyway 管理 schema，Hibernate 仅校验

jwt:
  secret: ${JWT_SECRET:...}
  expiration: ${JWT_EXPIRATION:604800}  # 7天
```

### 前端配置

开发模式下 Vite 代理 API 请求至后端，无需额外配置。生产环境通过 Nginx 反向代理。

## 测试账号

Flyway 迁移 V3 自动插入以下测试用户（密码统一为 `password123`）：

| 用户名 | 密码 | 昵称 |
|--------|------|------|
| admin | password123 | 管理员 |
| alice | password123 | 爱丽丝 |
| bob | password123 | 鲍勃 |
| charlie | password123 | 查理 |

## API 概览

### 认证
```
POST   /api/auth/login              登录（用户名/手机号/邮箱）
POST   /api/auth/register           注册
POST   /api/auth/logout             登出
POST   /api/auth/send-reset-code    发送密码重置验证码
POST   /api/auth/reset-password     重置密码
```

### 联系人
```
GET    /api/contacts                联系人列表
POST   /api/contacts                发送好友请求
PUT    /api/contacts/{id}/accept    接受好友请求
DELETE /api/contacts/{id}           删除联系人
GET    /api/contacts/requests       好友请求列表
```

### 消息
```
GET    /api/messages/{contactId}    历史消息（分页）
```

### 用户资料
```
GET    /api/user/profile            获取个人资料
PUT    /api/user/profile            更新个人资料
PUT    /api/user/password           修改密码
```

### WebSocket 端点
```
连接:    /ws
发送:    /app/chat.send
已读:    /app/chat.read
订阅:    /user/queue/messages, /user/queue/receipts, /topic/online
```

## 开发指南

### 后端开发
```bash
cd backend

mvn clean compile          # 编译
mvn test                   # 运行测试
mvn package -DskipTests    # 打包
mvn spring-boot:run        # 启动开发服务
```

### 前端开发
```bash
cd frontend

npm install                # 安装依赖
npm run dev                # 开发模式（热重载）
npm run build              # 生产构建（vue-tsc + vite build）
npm run lint               # 代码检查
```

### 数据库迁移

数据库变更统一通过 Flyway 管理，迁移文件位于 `backend/src/main/resources/db/migration/`。

新增迁移示例：
```sql
-- V4__add_message_recall.sql
ALTER TABLE messages ADD COLUMN recalled_at DATETIME DEFAULT NULL;
```

应用启动时自动执行未应用的迁移，无需手动操作。

## 故障排除

| 问题 | 原因 | 解决 |
|------|------|------|
| `Access denied for user` | MySQL 数据卷残留旧凭证 | `docker compose down -v` 后重建 |
| 数据库表为空 | jar 未重新构建，Flyway 未包含在镜像中 | `cd backend && mvn package -DskipTests` 后重建 |
| 登录报 Bad credentials | 密码哈希不匹配 | 确认使用正确测试密码 `password123` |
| 前端构建失败 exit code 2 | TypeScript 类型检查错误 | 本地运行 `npx vue-tsc --noEmit` 定位 |

### 日志位置
- 后端日志：`backend/logs/chat-web.log`
- Docker 日志：`docker compose logs -f <service>`
- Nginx 日志：容器内 `/var/log/nginx/`

## 许可证

MIT License
