# 红书社区（RedNote）——全栈启动与验证指南

> **目标**：使用 **Docker Desktop** 在 5–10 分钟内一键启动全栈系统（MySQL 8 + Redis 7 + RabbitMQ 3 + MinIO + Spring Boot 3 + Vue 3）。

---

## 1. 环境准备

- 安装并启动 **Docker Desktop**（支持 `docker compose`）
- 确保本机端口未被占用：`80`（前端）、`8080`（后端）、`3306`（MySQL）、`6379`（Redis）、`5672/15672`（RabbitMQ）、`9000/9001`（MinIO）

> 提示：若本机 80 端口被占用，可将 `docker-compose.yml` 中 `frontend` 的 `"80:80"` 改为 `"8088:80"` 后访问 `http://localhost:8088`。

## 2. 一键启动（Docker Desktop）

在 `03-源码/` 目录下执行（本项目遵循 §6.2 安全约束，所有数据库/中间件口令与 JWT 密钥均通过外部 `.env` 注入，源码中不含明文密钥回退值）：

```bash
# 1. 初始化环境变量文件（必需），并按需替换其中的 CHANGE_ME_* 口令与 JWT_SECRET
cp .env.example .env
# 或使用脚手架脚本生成：bash ../02-开发Skill/project-scaffold/scripts/init-env.sh .

# 2. 一键构建并后台启动全部 6 个容器（MySQL / Redis / RabbitMQ / MinIO 均配置 healthcheck）
docker compose up -d --build

# 3. 查看容器运行与健康检查状态
docker compose ps
```

等待 `rednote-backend` 首次启动完成（自动执行 Flyway 建表 + 种子演示数据初始化），可通过以下命令确认健康状态：

```bash
curl http://localhost:8080/actuator/health
# 预期返回：{"status":"UP",...}
```

## 3. 访问地址与演示账号

| 服务 | 访问地址 | 默认账号 / 密码 |
|---|---|---|
| **红书社区 Web 前端** | `http://localhost` | 见下方 3 类角色账号 |
| **后端 Swagger / OpenAPI** | `http://localhost:8080/swagger-ui.html` | Bearer JWT |
| **RabbitMQ 管理后台** | `http://localhost:15672` | 见 `.env` 中 `RABBITMQ_USER` / `RABBITMQ_PASS` |
| **MinIO 对象存储控制台** | `http://localhost:9001` | 见 `.env` 中 `MINIO_ACCESS_KEY` / `MINIO_SECRET_KEY` |

### 社区 3 类角色测试账号（密码统一为 `RedNote@123`）

| 角色 | 登录入口 | 用户名 | 密码 | 可演示的核心场景 |
|---|---|---|---|---|
| 社区用户 (`USER`) | `/login` | `user` | `RedNote@123` | 浏览双列瀑布流、搜索、点赞/收藏/评论、1 对 1 社区私信、左下角「更多」分组浮层与深浅色切换；进入「创作服务平台」（`/publish`）发布图文/视频笔记、测试敏感词机审、草稿提审/申诉、查看个人数据看板；验证无法进入审核台与超管面板 |
| 内容审核员 (`REVIEWER`) | `/ops/login` | `reviewer` | `RedNote@123` | 拥有全局笔记可见性：进入「审核工作台」审批待审/申诉笔记、处置违规举报下架；验证无法看到「用户权限」及全站运营看板 |
| 超级管理员 (`SUPER_ADMIN`) | `/admin/login` | `admin` | `RedNote@123` | 最高权限：进入「超管控制台」管理全站用户（任命/撤销审核员、封禁/解封账号）、审核内容、查看全站平台运营数据看板并手动重算宽表 |

## 4. 一键运行架构守卫与单元测试

```bash
# 1. 四层整洁架构依赖方向守卫（0 违规）
python3 ../02-开发Skill/module-generator/scripts/check-layering.py backend/src/main/java/com/rednote

# 2. 代码质量与安全规范扫描
python3 ../02-开发Skill/test-and-quality/scripts/check-quality.py backend/src/main/java/com/rednote

# 3. 源码结构与架构文档反向扫描
python3 ../02-开发Skill/arch-doc-sync/scripts/scan-structure.py backend

# 4. 运行 28 个 JUnit 5 核心单元测试（二选一）
# 方式 A：在 IntelliJ IDEA 中打开 backend/pom.xml，Maven home path 选 Bundled (Maven 3)、SDK 选 JDK 21，点击右侧 Maven -> Lifecycle -> test
# 方式 B：命令行使用 Docker Maven 镜像一键运行
docker run --rm -v "$(pwd)/backend":/app -w /app maven:3.9-eclipse-temurin-21 mvn test
```

### 在 IntelliJ IDEA（Bundled Maven 3）中本地调试后端

如果你想在 IDEA 中断点调试或走查代码，同时用 Docker Desktop 托管全部中间件：

```bash
# 仅启动 4 个基础中间件（MySQL / Redis / RabbitMQ / MinIO）
docker compose up -d mysql redis rabbitmq minio
```

然后在 IntelliJ IDEA 中：
1. `File → Open` 打开 `03-源码/backend/pom.xml`（选择 Open as Project）；
2. `Settings → Build, Execution, Deployment → Build Tools → Maven` 确认 **Maven home path = Bundled (Maven 3)**；
3. `Project Structure → Project SDK` 选择本机 **JDK 21**；
4. 直接运行 `RedNoteApplication` 启动后端（`http://localhost:8080`），或点击 Maven 面板 `test` 一键跑完 28 个单元测试。

## 5. 停止与清理

```bash
docker compose down        # 停止并移除容器（保留数据库卷）
docker compose down -v     # 彻底清空容器与测试数据卷
```
