# rebook — 红书社区（RedNote）

仿小红书图文/视频内容社交与创作者数据平台（Spring Boot 3 + JDK 21 + Vue 3 + TypeScript + MySQL 8 + Redis 7 + RabbitMQ 3 + MinIO）。

## 仓库目录结构

- `00-提交清单.md`：交付物核对与自评清单
- `01-架构设计文档/`：五视图架构设计说明书、17 个 Mermaid 源文件与 10 份独立 ADR
- `02-开发Skill/`：5 个项目专属 AI 开发 Skill 与自动化守卫脚本（分层、质量、结构扫描、部署检查）
- `03-源码/`：后端、前端、OpenAPI 3.0 契约（44/44 端点）与 Docker Compose 一键编排
- `04-演示/`：答辩 PPT 大纲、演示视频分镜脚本与截图说明
- `05-附录/`：选题申报表、竞品分析与 AI 使用说明
- `.github/workflows/ci.yml`：GitHub Actions 持续集成门禁（分层/质量/部署校验 + 28 个后端单测 + 前端类型检查与构建）

## 快速启动

详见 [03-源码/README.md](03-源码/README.md)：

```bash
cd 03-源码
cp .env.example .env
docker compose up -d --build
```
