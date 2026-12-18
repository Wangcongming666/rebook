# AI Skill 使用与迭代反思记录（`usage-log.md`）

> 本文件记录开发过程中 6 次真实使用本项目 Skill 的全过程，重点体现**“AI 初版暴露架构问题 → 人工修正 → 沉淀回 Skill 规则”**的迭代闭环。

## 汇总一览表

| 序号 | 日期 | 场景 | 使用的 Skill | AI 初版暴露的问题 | 我的修正 | Skill 是否迭代 |
|---|---|---|---|---|---|---|
| 1 | 2026-04-10 | 初始化项目目录与 `.env` 模板 | `project-scaffold` | 把默认 JWT Secret 写成了短字符串 `"rednote123"`，且未排除 `.env` | 改为 ≥64 字节环境变量占位，补齐 `.gitignore` | 是（补充密钥长度约束） |
| 2 | 2026-04-18 | 生成 `Note` 笔记与 6 状态机模块 | `module-generator` | 在 `domain/note/Note.java` 中直接加了 `@TableName("t_note")` 注解 | 拆分纯领域实体 `Note` 与持久化对象 `NotePO`，`check-layering.py` 验证通过 | 是（在反例中补充 R-02 对比） |
| 3 | 2026-04-26 | 生成 `Interaction` 点赞/评论模块 | `module-generator` | Controller 中直接注入了 `NoteLikeMapper` 做计数查询 | 收敛到 `InteractionAppService`，并在表层增加联合唯一索引防重 | 是（将 R-01 写入自动校验脚本） |
| 4 | 2026-05-06 | 新增 `Notification` 异步站内信消费 | `module-generator` | 未设置 `event_id` 唯一键且用自动 ACK，重发消息产生重复通知 | 增加 `event_id` 唯一索引、改为手动 ACK + DLX 死信队列 | 是（补充幂等消费自检项） |
| 5 | 2026-05-18 | 编写核心单测与代码质量扫描 | `test-and-quality` | 异常分支里出现了 `e.printStackTrace()`，且单测尝试启动完整 Spring 上下文 | 改为 `@Slf4j` 结构化日志，领域与服务单测改用纯 JUnit 5 + Mockito | 是（编写 `check-quality.py` 拦截） |
| 6 | 2026-06-05 | 源码定稿后同步五视图文档与代码索引 | `arch-doc-sync` | 文档第 4 章漏掉了后来新增的 `t_report` 举报表与 `t_note.version` 乐观锁字段 | 运行 `scan-structure.py` 提取真实 SQL 与端点，反向补齐文档第 4/5 章与附录 C | 是（增加 SQL 表清单自动对比） |

---

## 详细迭代案例

### 记录 1 · 2026-04-18：生成 `Note` 领域模型时阻断框架侵入（R-02）
- **场景**：新增笔记内容管理模块（含 6 状态机与多图存储）。
- **使用的 Skill**：`module-generator`
- **AI 初次产出**：生成了 `Note.java`，但在类上直接标注了 `@TableName("t_note")` 和 `@TableField(typeHandler = JacksonTypeHandler.class)`，导致 `domain` 层直接依赖 MyBatis-Plus。
- **我的修正**：
  1. 剥离 `domain/note/Note.java` 中所有框架注解，将其改造为纯 Java 领域对象，内置 `submitForReview()`、`approve()`、`reject()`、`appeal()`、`takedown()` 状态机方法；
  2. 在 `infrastructure/persistence/po/NotePO.java` 承载数据库映射，`NoteRepositoryImpl` 负责 `Note <-> NotePO` 转换。
- **为什么**：若领域实体耦合 ORM 框架，不仅破坏整洁分层（R-02），还会导致状态机单测被迫依赖数据库或框架初始化。
- **对 Skill 的改进**：在 `module-generator/scripts/check-layering.py` 中新增 `FORBIDDEN_DOMAIN_PREFIXES` 列表，显式拦截 `com.baomidou` 与 `org.springframework`，并在 `SKILL.md` 第 7 节加入该反例。

### 记录 2 · 2026-04-26：修正点赞接口跨层调用与并发重复写入（R-01）
- **场景**：实现小红书笔记点赞与取消点赞接口。
- **使用的 Skill**：`module-generator`
- **AI 初次产出**：在 `InteractionController` 中先用 `noteLikeMapper.selectCount(...)` 判断是否已赞，再调 Service；高并发连点时存在竞态条件且违反四层依赖。
- **我的修正**：
  1. 彻底移除 Controller 对 Mapper 的依赖，所有逻辑下沉至 `InteractionAppService.toggleLike()`；
  2. 在 `t_note_like` 上建立联合唯一索引 `UK(note_id, user_id)`，捕获 `DuplicateKeyException` 按幂等返回。
- **为什么**：应用层与数据库唯一约束共同保障并发防重（NFR-02），接入层只能负责路由与参数校验。
- **对 Skill 的改进**：将 `check-layering.py` 接入 GitHub Actions CI 第一阶段，杜绝任何跨层调用合入主干。

### 记录 3 · 2026-05-06：完善 RabbitMQ 站内信幂等与死信兜底
- **场景**：接入 RabbitMQ 异步通知消费者 `NotificationConsumer`。
- **使用的 Skill**：`module-generator`
- **AI 初次产出**：仅写了简单的 `@RabbitListener` 直接插入 `t_notification`，未做幂等去重与死信队列声明。
- **我的修正**：为每条 `DomainEvent` 生成全局 `eventId`，在 `t_notification` 增加 `event_id` 唯一索引，并配置 `rednote.dlx.exchange` 与 `rednote.notify.dlq`。
- **为什么**：RabbitMQ 保障至少一次投递，无幂等键会在网络闪断重试时造成重复红点与重复站内信。
- **对 Skill 的改进**：在 `module-generator/SKILL.md` 前置条件第 4 条与自检清单中新增异步事件幂等核对要求。

### 记录 4 · 2026-05-18：通过质量脚本拦截 `printStackTrace` 并提速单测
- **场景**：补充 15+ 核心业务单元测试与代码规范巡检。
- **使用的 Skill**：`test-and-quality`
- **AI 初次产出**：生成的 MinIO 异常捕获块使用了 `e.printStackTrace()`，且单测类全部加了 `@SpringBootTest` 导致未启动 MySQL 时 CI 报错。
- **我的修正**：全部替换为 `@Slf4j` 规范日志；领域与服务单测改用纯 JUnit 5 + Mockito，脱离外部中间件 2 秒跑完。
- **为什么**：裸 `printStackTrace` 绕过日志分级与 `traceId` 追踪，且违反任务书 6.2 节硬性要求。
- **对 Skill 的改进**：新增可执行脚本 `test-and-quality/scripts/check-quality.py`，自动扫描并统计有效代码行数。

### 记录 5 · 2026-06-05：使用 `arch-doc-sync` 修复文档与 SQL 漂移
- **场景**：编码完成后对照核验五视图架构说明书。
- **使用的 Skill**：`arch-doc-sync`
- **AI 初次产出**：早期文档第 4 章数据字典只写了 10 张表，漏掉了后期在实现 C2 乐观锁和举报表时补充的 `t_note.version` 和 `t_report`。
- **我的修正**：运行 `scan-structure.py` 提取全部 14 张表（含后期新增的 `t_report`、`t_direct_message`）与 REST 端点，逐一核对回填至《架构设计说明书》第 4.2 节、第 8.1 节追溯矩阵及附录 C 代码索引。
- **为什么**：任务书明确规定“ER 图与实际建表不一致扣 4 分”，必须以代码与 SQL 为单一事实源反向校验文档。
- **对 Skill 的改进**：在 `arch-doc-sync/scripts/scan-structure.py` 中增加自动解析 `CREATE TABLE` 清单功能。
