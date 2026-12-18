---
name: module-generator
description: 在红书社区（RedNote）Spring Boot 3 后端项目中按四层整洁架构生成新的业务模块或接口。当用户要求"新增/创建/扩展 XX 模块、接口、实体、迁移脚本"或生成 Controller、AppService、Domain Entity、Repository 时使用。严格遵守 controller->application->domain<-infrastructure 单向依赖（R-01~R-05），统一返回 Result<T>，禁止 domain 引入框架注解。
---

# 红书社区（RedNote）· 四层业务模块生成器

## 1. 适用场景
- 新增业务模块（如话题、收藏夹、举报、活动专栏）
- 为现有 7 大模块补充新的 REST 接口、领域方法或数据库表
- 生成配套 Flyway 迁移脚本与 JUnit 5 单元测试

## 2. 前置条件
生成代码前必须向用户确认或从设计文档核对以下 4 项，不得臆造：
1. 所属业务上下文名称（小写，如 `note` / `interaction` / `moderation`）与核心实体名（大驼峰）
2. 数据表字段、索引与唯一约束（同步对照第 4 章数据字典）
3. REST 接口路径、请求/响应 DTO 及所需角色权限（`USER` / `REVIEWER` / `SUPER_ADMIN`）
4. 是否涉及状态流转或异步事件（若涉及，须明确状态枚举与 RabbitMQ Routing Key）

## 3. 执行步骤
1. 先在 `03-源码/docs/api/openapi.yaml` 登记接口路径、参数与响应模型（契约优先）
2. 读取 `templates/` 下四层模板，在对应包下生成文件：
   - `controller/{Module}Controller.java`：仅做 `@Valid` 校验、鉴权注解与路由，返回 `Result<T>`
   - `application/{module}/{Module}AppService.java`：用例编排、`@Transactional` 边界、缓存失效与发布 MQ 事件
   - `domain/{module}/{Entity}.java` 与 `{Entity}Repository.java`：纯业务规则、状态机校验与仓储接口
   - `infrastructure/persistence/{Entity}RepositoryImpl.java` & Mapper：实现领域仓储接口
3. 若新增表或字段，在 `backend/src/main/resources/db/migration/` 生成 `V{N}__{desc}.sql`
4. 运行分层守卫脚本验证依赖方向：
   `python3 02-开发Skill/module-generator/scripts/check-layering.py 03-源码/backend/src/main/java/com/rednote`
5. 在 `backend/src/test/java/com/rednote/` 补充 ≥3 个单元测试（正常流 + 权限/状态异常 + 边界条件）

## 4. 本项目强制约束（与架构文档 L4 / V7 完全一致，违反即报错）
- **R-01**：**禁止** `controller` 直接导入或调用 `infrastructure`（Mapper/RepositoryImpl/RedisTemplate）
- **R-02**：**禁止** `domain` 层出现任何框架包（`org.springframework.*`、`com.baomidou.*`、`jakarta.servlet.*`、`org.apache.ibatis.*`）
- **R-03**：**禁止** `infrastructure` 层反向依赖 `application` 或 `controller`
- **R-04**：`@Transactional(rollbackFor = Exception.class)` 仅允许标注在 `application` 层 public 方法
- **R-05**：所有对外 REST 接口统一返回 `Result<T>`；业务异常统一抛 `BizException(ErrorCode)`
- 日志统一使用 `@Slf4j`，禁止 `System.out.println` 与裸 `e.printStackTrace()`
- 列表查询必须分页（最大 `size <= 50`），禁止无条件全表查询与循环内查库（N+1）

## 5. 输出物清单
- 四层 Java 源码文件（Controller / AppService / Domain Entity & Repository / Infrastructure Impl & Mapper）
- Request / Response DTO
- Flyway SQL 迁移脚本（如涉及表结构变更）
- 对应 JUnit 5 单元测试与 OpenAPI 片段

## 6. 自检清单
- [ ] `check-layering.py` 退出码为 0（0 处违规）
- [ ] `domain` 层无任何 Spring / MyBatis import
- [ ] 状态流转调用领域方法而非裸 `setStatus`
- [ ] 列表接口具备分页上限校验，写接口具备 RBAC 注解与行级归属校验
- [ ] `openapi.yaml` 已同步更新

## 7. 常见错误与反例

**错误 1：Controller 越过应用层直接调 Mapper 或写业务逻辑**
```java
// 错误（违反 R-01）
@PostMapping("/api/notes/{id}/like")
public Result<Void> like(@PathVariable Long id) {
    noteLikeMapper.insert(new NoteLikePO(id, currentUserId())); // 直接调基础设施层！
    return Result.ok();
}
```
```java
// 正确
@PostMapping("/api/notes/{id}/like")
public Result<ToggleLikeVO> toggleLike(@PathVariable Long id) {
    return Result.ok(interactionAppService.toggleLike(SecurityUtil.currentUserId(), id));
}
```

**错误 2：Domain 实体直接加 `@TableName` 或 `@Component` 注解**
```java
// 错误（违反 R-02）
import com.baomidou.mybatisplus.annotation.TableName;
@TableName("t_note")
public class Note { ... }
```
正确做法：`domain/note/Note.java` 保持纯 Java 对象（POJO），数据库映射实体 `NotePO.java` 放在 `infrastructure/persistence/po/` 并由 `NoteRepositoryImpl` 转换。
