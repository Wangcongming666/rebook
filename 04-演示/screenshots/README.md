# 关键截图清单（`screenshots/`，需 ≥ 12 张）

请在通过 Docker Desktop 启动系统（`docker compose up -d --build`）后，按以下清单截取 12 张清晰界面图保存至本目录：

1. `01-discover-feed.png`：小红书双列瀑布流发现页（含频道筛选、热门话题与左下角「更多」分组浮层）
2. `02-note-detail-comments.png`：笔记沉浸式详情弹窗（多图轮播 + 点赞收藏 + 两级嵌套评论）
3. `03-creator-platform.png`：小红书创作服务平台首页与图文/视频发布编辑器（含 MinIO 上传）
4. `04-note-state-machine.png`：「笔记管理 / 我的笔记」6 状态列表（展示 DRAFT / PENDING_REVIEW / PUBLISHED / REJECTED / APPEALING）
5. `05-reviewer-moderation.png`：内容审核员工作台（待审核队列 + 违规举报处置，`/ops/login` 登录）
6. `06-notifications-messages.png`：异步通知中心（未读红点 + 审核/互动站内信）与 1 对 1 社区私信会话
7. `07-creator-analytics.png`：创作者数据看板（ECharts 7/30 日曝光/点赞/收藏趋势图）
8. `08-admin-dashboard.png`：超级管理员控制台（平台运营总览 + 用户与角色权限管理，`/admin/login` 登录）
9. `09-swagger-openapi.png`：后端 Swagger UI 接口文档界面（`http://localhost:8080/swagger-ui.html`）
10. `10-rabbitmq-console.png`：RabbitMQ 管理后台队列与死信交换机视图（`http://localhost:15672`）
11. `11-docker-desktop-containers.png`：Docker Desktop 中 6 个容器全部 `Running / Healthy` 截图
12. `12-skill-guard-terminal.png`：终端运行 `check-layering.py`、`check-quality.py` 与 `mvn test` 全绿截图
