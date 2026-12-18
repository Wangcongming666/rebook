# 红书社区（RedNote）开发用 AI Skill 包

本目录将《架构设计说明书》第 3 章（L4 分层规则 R-01~R-05）与第 5 章（V2 目录结构、V7 编码规范）固化为 **5 个项目专属 AI Skill**（3 个必交 + 2 个加分），确保 AI 编程工具在本项目中产出**严格符合四层整洁架构**的代码与文档。

## Skill 清单

| 序号 | Skill 名称 | 类别 | 触发场景 | 附带可执行资产 |
|---|---|---|---|---|
| 1 | [`project-scaffold`](./project-scaffold/SKILL.md) | 必交 | 初始化项目目录、环境变量模板与容器基线 | `scripts/init-env.sh`, `templates/.env.example` |
| 2 | [`module-generator`](./module-generator/SKILL.md) | 必交 | 新增业务模块/接口/迁移脚本，强制四层单向依赖 | `templates/`（4 层模板）, `scripts/check-layering.py` |
| 3 | [`arch-doc-sync`](./arch-doc-sync/SKILL.md) | 必交 | 源码变更后扫描模块、接口与 SQL，反向同步文档 | `scripts/scan-structure.py` |
| 4 | [`test-and-quality`](./test-and-quality/SKILL.md) | 加分 | 补充 JUnit 5 单测与扫描日志/异常/密钥规范 | `scripts/check-quality.py` |
| 5 | [`deploy`](./deploy/SKILL.md) | 加分 | 检查 Docker Compose 配置与部署后健康探针 | `scripts/deploy-check.sh` |

## 一键运行架构与质量守卫脚本

```bash
# 1. 校验四层架构依赖方向（R-01 ~ R-03）
python3 02-开发Skill/module-generator/scripts/check-layering.py 03-源码/backend/src/main/java/com/rednote

# 2. 扫描源码结构并生成架构文档对照清单
python3 02-开发Skill/arch-doc-sync/scripts/scan-structure.py 03-源码/backend

# 3. 扫描代码规范（禁用 System.out / printStackTrace / 明文密钥）
python3 02-开发Skill/test-and-quality/scripts/check-quality.py 03-源码/backend/src/main/java/com/rednote
```

## 使用与迭代记录

详见 [`usage-log.md`](./usage-log.md)（记录 6 次真实开发过程中的 AI 纠偏与 Skill 规则迭代闭环）。
