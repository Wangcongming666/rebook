---
name: project-scaffold
description: 初始化红书社区（RedNote）全栈项目脚手架、Docker Compose 基础设施与环境变量配置。当用户要求"初始化红书社区环境""搭脚手架""生成 .env 配置""重置 Flyway 基线"时触发。严格遵循开发视图 V2 目录结构与 V5 零明文密钥规范。
---

# 红书社区（RedNote）· 项目脚手架与规范初始化

## 1. 适用场景
- 首次克隆仓库后一键初始化 `.env` 环境变量与目录结构
- 在新机器或 Docker Desktop 环境下还原 MySQL/Redis/RabbitMQ/MinIO 运行环境
- 新增环境配置（`dev` / `test` / `prod`）时统一配置注入方式

## 2. 前置条件
1. 已安装 Docker Desktop（含 `docker compose`）与 Python 3.10+
2. 确认目标根目录为 `03-源码/`，包含 `backend/`、`frontend/` 与 `docs/api/`
3. 严禁直接修改生产密钥后提交至 Git

## 3. 执行步骤
1. 检查 `03-源码/backend/src/main/java/com/rednote/` 下 5 个顶层包是否存在：`common`、`controller`、`application`、`domain`、`infrastructure`
2. 执行 `bash 02-开发Skill/project-scaffold/scripts/init-env.sh`，基于 `templates/.env.example` 生成本地 `.env`
3. 核对 `03-源码/.gitignore` 已排除 `.env`、`target/`、`node_modules/`、`dist/`
4. 核对 `backend/src/main/resources/application.yml` 与 `docker-compose.yml` 所有敏感项均采用纯环境变量 `${ENV_VAR}` 注入（禁止明文回退值）
5. 验证 `docker compose config` 语法无误

## 4. 本项目强制约束（违反即视为错误）
- **禁止**在 `application.yml` 或 `docker-compose.yml` 中硬编码生产密码或弱 JWT Secret（长度必须 ≥32 字符）
- **禁止**打破 V2 目录结构在 `com.rednote` 根目录平铺 `service`/`dao` 混合包
- **必须**将建表 SQL 放入 `backend/src/main/resources/db/migration/V{N}__{desc}.sql` 由 Flyway 托管
- **必须**确保评审人按 `03-源码/README.md` 在 10 分钟内通过 Docker Desktop 启动全栈

## 5. 输出物清单
- `03-源码/.env`（本地运行，不入库）
- 标准化的 `backend/`、`frontend/`、`docs/api/` 目录骨架
- 合规的 `.gitignore` 与 `docker-compose.yml`

## 6. 自检清单
- [ ] `git status` 未追踪 `.env`、`target/`、`node_modules/`
- [ ] `docker compose config` 返回退出码 0
- [ ] Flyway 迁移脚本命名符合 `V{版本}__{描述}.sql`
- [ ] 顶层 5 个 Java 包与开发视图 V2 一一对应

## 7. 常见错误与反例

**错误 1：把明文密码和 JWT 密钥直接写死在配置文件并提交 Git**
```yaml
# 错误
rednote:
  jwt:
    secret: "123456"
```
```yaml
# 正确（仅通过外部环境变量注入，禁止硬编码任何明文默认值）
rednote:
  jwt:
    secret: ${JWT_SECRET}
```

**错误 2：省略 Flyway，把建表语句做成手工执行的散落 SQL 文件**
手工执行会导致 ER 图、数据字典与容器首次启动的表结构脱节，必须交由 Flyway 在 Spring Boot 启动时自动迁移。
