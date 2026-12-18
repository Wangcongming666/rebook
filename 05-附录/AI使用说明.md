# AI 辅助开发使用说明（学术诚信必交文件）

> 本文件依据《软件体系架构》课程大作业任务书第十二章要求撰写，如实披露本项目使用 AI 工具的范围、比例、人工纠偏案例与诚信声明。

---

## 1. 使用的 AI 工具清单与主要用途

| 工具名称 | 主要用途 | 使用边界与约束 |
|---|---|---|
| Antigravity / AI 编程助手 | 1. 按项目专属 Skill（`02-开发Skill/`）生成四层代码骨架、DTO 与单测样板；<br>2. 辅助绘制 Mermaid 矢量架构图与润色文档排版；<br>3. 协助编写 Docker Compose 多阶段构建配置与排查编译错误 | 所有核心架构决策（ADR-001~010）、数据库表结构、状态机流转规则与权限边界均由本人主导审定；AI 产出的代码必须通过 `check-layering.py` 与 `check-quality.py` 门禁检查 |

---

## 2. AI 生成内容占比估算

- **架构决策与五视图设计**：核心选题裁剪、7 大限界上下文划分、10 条 ADR 权衡取舍及容量估算公式由本人设计主导，AI 协助格式化与 Mermaid 绘图（约占文档排版工作量 40%）。
- **后端与前端源码**：约 **55%–60%** 的样板代码（PO/Mapper、DTO、基础 Vue 页面结构）由 AI 在项目专属 Skill 约束下辅助生成，其余 **40%–45%**（状态机规则、防重与幂等事务控制、RabbitMQ 死信配置、安全隔离与联调修正）由本人逐行审查、修改并验证。

---

## 3. “AI 初版 → 人工修正终版”具体案例（共 3 例）

### 案例 1：剥离领域实体对 MyBatis-Plus 框架的违规依赖（违反 R-02）

- **问题**：AI 初版在 `domain/note/Note.java` 上直接添加了 `@TableName("t_note")` 与 `@Version`，破坏了四层整洁架构“领域层零框架依赖”原则。
- **AI 初版（错误）**：
```java
package com.rednote.domain.note;

import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.Version;

@TableName("t_note")
public class Note {
    private Long id;
    private String status; // 裸字符串，无状态机校验
    @Version
    private Integer version;
}
```
- **人工修正终版（正确）**：
```java
package com.rednote.domain.note;

public class Note {
    private Long id;
    private NoteStatus status; // 显式 6 状态机枚举
    private int version;

    public void transitionTo(NoteStatus target, String reason) {
        if (this.status == null || !this.status.canTransitionTo(target)) {
            throw new BizException(ErrorCode.INVALID_STATE_TRANSITION);
        }
        this.status = target;
    }
}
```
> 并将 `@TableName` 与 `@Version` 下沉至 `infrastructure/persistence/po/NotePO.java`，同步将此规则固化到 `check-layering.py`。

---

### 案例 2：修复点赞接口高并发竞态与重复记数漏洞

- **问题**：AI 初版在点赞时采用先 `SELECT` 判空再 `INSERT` 并直接 `like_count + 1`，在 100ms 并发连点下会出现重复记录与计数漂移。
- **AI 初版（存在并发隐患）**：
```java
if (noteLikeMapper.selectCount(wrapper) == 0) {
    noteLikeMapper.insert(like);
    noteMapper.incLikeCount(noteId); // 并发请求可能重复执行两次！
}
```
- **人工修正终版（数据库联合唯一索引 + 幂等返回值）**：
```java
boolean inserted = interactionRepository.insertLikeIgnoreDuplicate(noteId, userId);
if (inserted) {
    noteRepository.adjustLikeCount(noteId, 1);
    evictDetail(noteId);
    publishIfNotSelf(...);
    return new ToggleLikeVO(true, note.getLikeCount() + 1);
}
return new ToggleLikeVO(true, note.getLikeCount()); // 并发冲突幂等返回
```

---

### 案例 3：补齐 RabbitMQ 站内信消费幂等键与手动 ACK 死信兜底

- **问题**：AI 初版的 `NotificationConsumer` 使用默认自动 ACK 且未去重，消息重投时产生重复站内信，消费失败时无限重试阻塞队列。
- **AI 初版（缺少幂等与 DLX）**：
```java
@RabbitListener(queues = "rednote.notify.queue")
public void onEvent(DomainEvent event) {
    notificationRepository.save(toEntity(event)); // 重试会插入重复记录
}
```
- **人工修正终版（`event_id` 唯一索引 + 手动 ACK + DLX）**：
```java
@RabbitListener(queues = RabbitMqConfig.NOTIFY_QUEUE)
public void onEvent(DomainEvent event, Channel channel, @Header(AmqpHeaders.DELIVERY_TAG) long tag) throws IOException {
    try {
        if (notificationRepository.saveIdempotent(n)) {
            cachePort.increment(UNREAD_KEY_PREFIX + event.getReceiverId(), 1L, 86400);
        }
        channel.basicAck(tag, false);
    } catch (Exception e) {
        log.error("站内信消费异常，路由至死信队列 eventId={}", event.getEventId(), e);
        channel.basicNack(tag, false, false);
    }
}
```

---

## 4. 学术诚信声明

本人郑重声明：
1. 本项目《红书社区（RedNote）》的核心架构设计、五视图权衡与关键代码改造均由本人主导完成；
2. 本人完全理解并能够在答辩现场清晰解释提交的全部核心代码、数据库表结构、状态机逻辑与架构决策；
3. 本项目不存在直接 fork 开源项目改名、代做或虚构数据等学术不端行为。

**声明人签名**：张三（学号：20230001）　　**日期**：2026-06-14
