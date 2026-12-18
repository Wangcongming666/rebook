---
name: test-and-quality
description: 为红书社区（RedNote）后端补充 JUnit 5 核心业务单元测试并执行代码质量规范扫描。当用户要求"写单元测试""检查代码规范""排查 System.out 或明文密钥""跑质量门禁"时触发。确保满足 ≥10 个核心单测、无裸 printStackTrace 与无硬编码密钥要求。
---

# 红书社区（RedNote）· 测试与代码质量保障（加分 Skill）

## 1. 适用场景
- 为 `domain` 状态机、敏感词过滤链及 `application` 核心服务编写单元测试
- 提交前自动化检查日志规范、异常处理与安全编码红线

## 2. 前置条件
1. 待测模块已通过 `check-layering.py` 分层检查
2. 明确测试目标类与异常边界（如非法状态迁移、重复点赞、越权访问）

## 3. 执行步骤
1. 针对 `domain` 层编写纯 JUnit 5 无容器单测（不启动 Spring Context，毫秒级执行）
2. 针对 `application` 层使用 `@ExtendWith(MockitoExtension.class)` Mock 仓储、缓存与 MQ 发布器，覆盖正常流 + 异常流
3. 运行质量检查脚本扫描违规代码：
   `python3 02-开发Skill/test-and-quality/scripts/check-quality.py 03-源码/backend/src/main/java/com/rednote`
4. 执行 `mvn test`（或 Docker Maven 镜像测试）确认所有用例 100% 通过

## 4. 本项目强制约束（违反即视为错误）
- **禁止**在生产代码中出现 `System.out.println`、`System.err.println` 或 `e.printStackTrace()`
- **禁止**在测试代码中忽略断言（每个 `@Test` 必须包含明确 `assertEquals`/`assertThrows`/`verify`）
- **禁止**在 SQL 中出现 `${` 拼接注入风险
- 核心业务单测总数必须 ≥ 10 个（本项目目标 ≥ 15 个）

## 5. 输出物清单
- `backend/src/test/java/com/rednote/**/*Test.java`
- `check-quality.py` 零违规扫描报告

## 6. 自检清单
- [ ] `check-quality.py` 返回 0 错误
- [ ] 单测总数 ≥ 15 个且覆盖 C1(RBAC/JWT)、C2(状态机)、C3(事件发布)、C4(看板计算)
- [ ] 所有单测可脱离外部 MySQL/Redis 独立一键运行

## 7. 常见错误与反例

**错误 1：测试里直接连本地 MySQL 导致 CI 流水线失败**
领域层与服务层单测必须通过 Repository 接口 Mock 隔离外部数据库，确保在任何环境均可秒级重复运行。

**错误 2：catch 异常后只写 `e.printStackTrace()` 吞掉错误**
```java
// 错误
catch (Exception e) { e.printStackTrace(); }
// 正确
catch (Exception e) { log.error("发布笔记异步事件失败 noteId={}", noteId, e); }
```
