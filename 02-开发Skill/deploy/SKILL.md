---
name: deploy
description: 检查并执行红书社区（RedNote）Docker Compose 多容器一键构建、部署与健康检查。当用户要求"Docker 部署""检查 docker-compose""验证服务启动""排查容器健康检查"时触发。确保评审人 10 分钟内可在 Docker Desktop 一键跑通全栈。
---

# 红书社区（RedNote）· 容器化构建与部署验证（加分 Skill）

## 1. 适用场景
- 使用 Docker Desktop 一键拉起 MySQL 8、Redis 7、RabbitMQ 3、MinIO、Backend、Frontend
- 部署前校验镜像多阶段构建配置、端口映射与健康检查探针
- 上线后执行自动化冒烟测试

## 2. 前置条件
1. 本机已启动 Docker Desktop，端口 `80 / 8080 / 3306 / 6379 / 5672 / 15672 / 9000 / 9001` 未被占用
2. `03-源码/docker-compose.yml` 与前后端 `Dockerfile` 就绪

## 3. 执行步骤
1. 在 `03-源码/` 下准备 `.env`（复制 `.env.example` 并填入有效口令与 ≥32 位 `JWT_SECRET`）
2. 运行静态部署预检脚本：
   `bash 02-开发Skill/deploy/scripts/deploy-check.sh 03-源码`
3. 在 `03-源码/` 执行 `docker compose up -d --build`
4. 等待 MySQL/Redis/RabbitMQ/MinIO 健康检查全部为 `healthy`
5. 验证后端健康端点 `curl http://localhost:8080/actuator/health` 返回 `{"status":"UP"}`
6. 访问 `http://localhost` 确认前端瀑布流正常加载 seeded 笔记数据

## 4. 本项目强制约束（违反即视为错误）
- **必须**采用多阶段 Dockerfile（编译与运行分离），避免将 Maven 缓存或 `node_modules` 打入运行镜像
- **必须**为 MySQL/Redis/RabbitMQ/MinIO 四个基础中间件全部配置 `healthcheck` 并让 `backend` 通过 `condition: service_healthy` 有序启动
- **禁止**在 `docker-compose.yml` 或 `application.yml` 中写入明文密码/JWT 密钥默认值，必须通过 `.env` 外部注入
- **禁止**在提交压缩包中夹带容器数据卷目录或编译产物 `target/`、`node_modules/`、`dist/`

## 5. 输出物清单
- 可一键运行的 `03-源码/docker-compose.yml`、`03-源码/.env.example`、`backend/Dockerfile`、`frontend/Dockerfile`
- 部署验证日志与截图（存入 `04-演示/screenshots/`）

## 6. 自检清单
- [ ] `deploy-check.sh` 静态检查全部通过
- [ ] 6 个容器状态全部为 `Up` 且 4 个中间件均为 `healthy`
- [ ] 3 类角色默认测试账号（`user` / `reviewer` / `admin`）均可按各自入口登录

## 7. 常见错误与反例

**错误 1：`backend` 仅配置 `depends_on: [mysql]` 未加 `condition: service_healthy`**
MySQL 容器启动后还需 10–20 秒初始化数据库，不加健康条件会导致 Spring Boot 启动瞬间连接被拒而退出。必须配合 `healthcheck` 与 `service_healthy`。
