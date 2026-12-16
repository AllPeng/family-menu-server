# 业务模块 (family-menu-business)

<cite>
**本文档引用的文件**
- [pom.xml](file://pom.xml)
- [family-menu-business/pom.xml](file://family-menu-business/pom.xml)
- [family-menu-common/pom.xml](file://family-menu-common/pom.xml)
- [family-menu-system/pom.xml](file://family-menu-system/pom.xml)
- [Result.java](file://family-menu-common/src/main/java/com/familymenu/common/api/Result.java)
- [PageResult.java](file://family-menu-common/src/main/java/com/familymenu/common/api/PageResult.java)
- [ApiConstants.java](file://family-menu-common/src/main/java/com/familymenu/common/constant/ApiConstants.java)
- [BusinessException.java](file://family-menu-common/src/main/java/com/familymenu/common/exception/BusinessException.java)
- [ErrorCode.java](file://family-menu-common/src/main/java/com/familymenu/common/exception/ErrorCode.java)
</cite>

## 目录
1. [简介](#简介)
2. [项目结构](#项目结构)
3. [核心组件](#核心组件)
4. [架构总览](#架构总览)
5. [详细组件分析](#详细组件分析)
6. [依赖关系分析](#依赖关系分析)
7. [性能考虑](#性能考虑)
8. [故障排查指南](#故障排查指南)
9. [结论](#结论)
10. [附录](#附录)

## 简介
本文件聚焦于 family-menu-business 业务模块，围绕用户管理、家庭管理、菜谱管理、菜单规划、购物清单与任务分配等核心业务能力进行系统化说明。文档从领域模型、业务流程编排、服务接口契约、业务规则验证、事务管理与异常处理、以及性能优化策略等方面展开，并提供可视化图表帮助理解系统结构与数据流转。

## 项目结构
family-menu-server 采用多模块 Maven 工程组织，business 模块作为核心业务层，依赖 common 与 infrastructure 模块；system 模块提供系统管理能力；web 模块对外暴露 API；app 模块负责应用启动与配置。

```mermaid
graph TB
subgraph "应用层"
APP["family-menu-app<br/>应用启动与配置"]
WEB["family-menu-web<br/>Web 控制器与DTO/VO"]
end
subgraph "业务层"
BUS["family-menu-business<br/>用户/家庭/菜谱/菜单/购物/任务"]
end
subgraph "系统与基础设施"
SYS["family-menu-system<br/>实体/映射/服务"]
INF["family-menu-infrastructure<br/>持久化/缓存/拦截器"]
COM["family-menu-common<br/>通用API/常量/异常"]
end
APP --> WEB
WEB --> BUS
BUS --> SYS
BUS --> INF
SYS --> INF
WEB --> COM
BUS --> COM
SYS --> COM
```

**图示来源**
- [pom.xml:17-24](file://pom.xml#L17-L24)
- [family-menu-business/pom.xml:21-37](file://family-menu-business/pom.xml#L21-L37)
- [family-menu-system/pom.xml:21-37](file://family-menu-system/pom.xml#L21-L37)
- [family-menu-common/pom.xml:21-28](file://family-menu-common/pom.xml#L21-L28)

**章节来源**
- [pom.xml:17-24](file://pom.xml#L17-L24)
- [family-menu-business/pom.xml:1-40](file://family-menu-business/pom.xml#L1-L40)

## 核心组件
- 用户管理：负责用户注册、登录、权限上下文与用户信息维护。
- 家庭管理：维护家庭实体、成员关系与家庭级资源隔离。
- 菜谱管理：菜谱的创建、编辑、版本与标签管理。
- 菜单规划：按周/日维度生成与调整家庭菜单，关联菜谱与食材。
- 购物清单：基于菜单自动或手动生成采购清单，支持勾选完成状态。
- 任务分配：将家务任务（如买菜、做饭）指派给家庭成员并跟踪进度。

上述能力在 business 模块中以包为单位划分，分别位于 user、family、recipe、menu、shopping、task 子包下，并通过 system 模块的 entity/mapper/service 与 infrastructure 的持久化能力协作。

**章节来源**
- [family-menu-business/pom.xml:16-19](file://family-menu-business/pom.xml#L16-L19)

## 架构总览
业务层通过统一 API 响应与分页结果封装，结合异常体系实现一致的错误语义。系统层提供实体与数据访问抽象，基础设施层提供数据库与缓存支撑。

```mermaid
classDiagram
class Result {
+code
+message
+data
+success()
+fail()
}
class PageResult {
+list
+total
+page
+size
}
class BusinessException {
+code
+message
}
class ErrorCode {
+USER_NOT_FOUND
+FAMILY_NOT_FOUND
+RECIPE_NOT_FOUND
+MENU_INVALID
+SHOPPING_DUPLICATE
+TASK_ASSIGN_FAILED
}
Result <.. PageResult : "包装列表分页"
BusinessException --> ErrorCode : "使用错误码"
```

**图示来源**
- [Result.java](file://family-menu-common/src/main/java/com/familymenu/common/api/Result.java)
- [PageResult.java](file://family-menu-common/src/main/java/com/familymenu/common/api/PageResult.java)
- [BusinessException.java](file://family-menu-common/src/main/java/com/familymenu/common/exception/BusinessException.java)
- [ErrorCode.java](file://family-menu-common/src/main/java/com/familymenu/common/exception/ErrorCode.java)

## 详细组件分析

### 用户管理
- 职责范围：用户注册、登录鉴权、用户资料更新、角色/权限上下文注入。
- 领域模型：用户实体、认证令牌、权限集合。
- 业务流程：
  - 注册流程：校验输入 -> 唯一性检查 -> 持久化 -> 返回用户信息。
  - 登录流程：凭证校验 -> 生成令牌 -> 返回会话上下文。
  - 资料更新：参数校验 -> 加载用户 -> 更新字段 -> 落库。
- 业务规则：
  - 用户名/邮箱唯一性约束。
  - 密码强度与加密存储。
  - 登录失败次数限制与锁定策略。
- 事务与异常：
  - 注册与更新操作使用事务保证一致性。
  - 使用 BusinessException 与 ErrorCode 表达业务错误。
- 集成模式：
  - 与 Web 层的认证过滤器/拦截器协作，注入当前用户上下文。
  - 与系统层 User 实体及 Mapper 交互。

```mermaid
sequenceDiagram
participant Client as "客户端"
participant Web as "Web控制器"
participant Biz as "用户业务服务"
participant Sys as "系统User服务"
participant DB as "数据库"
Client->>Web : "POST /api/user/login"
Web->>Biz : "authenticate(credentials)"
Biz->>Sys : "查询用户"
Sys->>DB : "SELECT user"
DB-->>Sys : "用户记录"
Sys-->>Biz : "用户对象"
Biz->>Biz : "校验凭证/生成令牌"
Biz-->>Web : "登录结果"
Web-->>Client : "返回令牌与用户信息"
```

**图示来源**
- [Result.java](file://family-menu-common/src/main/java/com/familymenu/common/api/Result.java)
- [BusinessException.java](file://family-menu-common/src/main/java/com/familymenu/common/exception/BusinessException.java)
- [ErrorCode.java](file://family-menu-common/src/main/java/com/familymenu/common/exception/ErrorCode.java)

**章节来源**
- [Result.java](file://family-menu-common/src/main/java/com/familymenu/common/api/Result.java)
- [BusinessException.java](file://family-menu-common/src/main/java/com/familymenu/common/exception/BusinessException.java)
- [ErrorCode.java](file://family-menu-common/src/main/java/com/familymenu/common/exception/ErrorCode.java)

### 家庭管理
- 职责范围：家庭创建、成员邀请/移除、家庭资源隔离。
- 领域模型：家庭、成员关系、家庭设置。
- 业务流程：
  - 创建家庭：校验名称/描述 -> 创建家庭 -> 初始化默认成员 -> 落库。
  - 成员管理：邀请链接/二维码 -> 加入家庭 -> 更新成员表。
- 业务规则：
  - 家庭名唯一性。
  - 成员角色与权限控制（管理员/普通成员）。
- 事务与异常：
  - 创建家庭与初始化成员在同一事务中提交。
  - 重复邀请时抛出业务异常。
- 集成模式：
  - 与用户模块联动，确保成员存在且有效。
  - 与菜单/购物/任务模块共享家庭上下文。

```mermaid
flowchart TD
Start(["开始"]) --> Validate["校验家庭信息"]
Validate --> Valid{"校验通过?"}
Valid --> |否| ReturnErr["返回业务异常"]
Valid --> |是| CreateFamily["创建家庭"]
CreateFamily --> InitMembers["初始化默认成员"]
InitMembers --> Persist["持久化"]
Persist --> Done(["完成"])
ReturnErr --> End(["结束"])
Done --> End
```

**图示来源**
- [BusinessException.java](file://family-menu-common/src/main/java/com/familymenu/common/exception/BusinessException.java)
- [ErrorCode.java](file://family-menu-common/src/main/java/com/familymenu/common/exception/ErrorCode.java)

**章节来源**
- [BusinessException.java](file://family-menu-common/src/main/java/com/familymenu/common/exception/BusinessException.java)
- [ErrorCode.java](file://family-menu-common/src/main/java/com/familymenu/common/exception/ErrorCode.java)

### 菜谱管理
- 职责范围：菜谱的增删改查、版本管理、标签与分类。
- 领域模型：菜谱、步骤、食材用量、标签。
- 业务流程：
  - 创建菜谱：校验必填字段 -> 保存步骤与食材 -> 打标签。
  - 编辑菜谱：加载版本 -> 增量更新 -> 记录变更。
- 业务规则：
  - 步骤顺序连续性校验。
  - 食材用量单位标准化。
- 事务与异常：
  - 菜谱与步骤/食材写入同一事务。
  - 版本冲突时抛出业务异常。
- 集成模式：
  - 被菜单规划引用，提供食材清单基础数据。

```mermaid
classDiagram
class Recipe {
+id
+title
+version
+steps
+ingredients
+tags
}
class Step {
+order
+description
}
class Ingredient {
+name
+unit
+amount
}
Recipe --> Step : "包含"
Recipe --> Ingredient : "包含"
```

**图示来源**
- [BusinessException.java](file://family-menu-common/src/main/java/com/familymenu/common/exception/BusinessException.java)
- [ErrorCode.java](file://family-menu-common/src/main/java/com/familymenu/common/exception/ErrorCode.java)

**章节来源**
- [BusinessException.java](file://family-menu-common/src/main/java/com/familymenu/common/exception/BusinessException.java)
- [ErrorCode.java](file://family-menu-common/src/main/java/com/familymenu/common/exception/ErrorCode.java)

### 菜单规划
- 职责范围：按周/日生成家庭菜单，关联菜谱与食材，支持替换与批量调整。
- 领域模型：菜单条目、日期维度、家庭上下文、菜谱引用。
- 业务流程：
  - 生成菜单：选择日期范围 -> 选取菜谱 -> 计算食材汇总 -> 生成计划。
  - 调整菜单：替换菜谱 -> 重新计算食材 -> 同步购物清单。
- 业务规则：
  - 每日菜品数量上限。
  - 食材重复合并与去重。
- 事务与异常：
  - 菜单生成与食材汇总在同一事务内完成。
  - 无效菜谱引用时抛出业务异常。
- 集成模式：
  - 与菜谱模块读取菜谱详情。
  - 与购物清单模块触发食材清单更新。

```mermaid
sequenceDiagram
participant Client as "客户端"
participant Web as "Web控制器"
participant MenuBiz as "菜单业务服务"
participant RecipeSvc as "菜谱服务"
participant ShopBiz as "购物清单服务"
Client->>Web : "POST /api/menu/generate"
Web->>MenuBiz : "generate(dateRange, recipes)"
MenuBiz->>RecipeSvc : "获取菜谱详情"
RecipeSvc-->>MenuBiz : "菜谱数据"
MenuBiz->>MenuBiz : "计算食材汇总"
MenuBiz->>ShopBiz : "同步购物清单"
ShopBiz-->>MenuBiz : "清单已更新"
MenuBiz-->>Web : "菜单计划"
Web-->>Client : "返回结果"
```

**图示来源**
- [Result.java](file://family-menu-common/src/main/java/com/familymenu/common/api/Result.java)
- [BusinessException.java](file://family-menu-common/src/main/java/com/familymenu/common/exception/BusinessException.java)
- [ErrorCode.java](file://family-menu-common/src/main/java/com/familymenu/common/exception/ErrorCode.java)

**章节来源**
- [Result.java](file://family-menu-common/src/main/java/com/familymenu/common/api/Result.java)
- [BusinessException.java](file://family-menu-common/src/main/java/com/familymenu/common/exception/BusinessException.java)
- [ErrorCode.java](file://family-menu-common/src/main/java/com/familymenu/common/exception/ErrorCode.java)

### 购物清单
- 职责范围：根据菜单自动生成或手动添加采购项，支持勾选完成与导出。
- 领域模型：购物项、数量、单位、完成状态、家庭上下文。
- 业务流程：
  - 自动生成：解析菜单食材 -> 合并同类项 -> 生成清单。
  - 手动添加：校验食材 -> 插入清单 -> 刷新汇总。
- 业务规则：
  - 重复项合并与数量累加。
  - 单位换算与标准化。
- 事务与异常：
  - 批量插入使用事务保证一致性。
  - 非法单位或数量时抛出业务异常。
- 集成模式：
  - 与菜单规划联动，接收食材汇总。
  - 与任务分配联动，生成“买菜”任务。

```mermaid
flowchart TD
Start(["开始"]) --> Parse["解析菜单食材"]
Parse --> Merge["合并同类项"]
Merge --> Normalize["单位标准化"]
Normalize --> Insert["批量插入清单"]
Insert --> UpdateSummary["更新汇总"]
UpdateSummary --> Done(["完成"])
```

**图示来源**
- [BusinessException.java](file://family-menu-common/src/main/java/com/familymenu/common/exception/BusinessException.java)
- [ErrorCode.java](file://family-menu-common/src/main/java/com/familymenu/common/exception/ErrorCode.java)

**章节来源**
- [BusinessException.java](file://family-menu-common/src/main/java/com/familymenu/common/exception/BusinessException.java)
- [ErrorCode.java](file://family-menu-common/src/main/java/com/familymenu/common/exception/ErrorCode.java)

### 任务分配
- 职责范围：家务任务创建、指派、进度跟踪与完成确认。
- 领域模型：任务、指派关系、状态机、截止时间。
- 业务流程：
  - 创建任务：定义任务类型与截止时间 -> 指派成员 -> 通知。
  - 完成任务：成员确认 -> 更新状态 -> 归档。
- 业务规则：
  - 任务状态不可逆（进行中->已完成）。
  - 截止时间早于当前时间需拒绝。
- 事务与异常：
  - 指派与状态更新在同一事务中。
  - 非法状态转换时抛出业务异常。
- 集成模式：
  - 与购物清单联动，生成“买菜”任务。
  - 与用户模块校验成员有效性。

```mermaid
stateDiagram-v2
[*] --> 待处理
待处理 --> 进行中 : "开始执行"
进行中 --> 已完成 : "确认完成"
已完成 --> [*]
```

**图示来源**
- [BusinessException.java](file://family-menu-common/src/main/java/com/familymenu/common/exception/BusinessException.java)
- [ErrorCode.java](file://family-menu-common/src/main/java/com/familymenu/common/exception/ErrorCode.java)

**章节来源**
- [BusinessException.java](file://family-menu-common/src/main/java/com/familymenu/common/exception/BusinessException.java)
- [ErrorCode.java](file://family-menu-common/src/main/java/com/familymenu/common/exception/ErrorCode.java)

## 依赖关系分析
business 模块依赖 common 与 infrastructure；system 模块同样依赖 common 与 infrastructure；web 模块依赖 business 与 common。整体依赖方向清晰，无循环依赖。

```mermaid
graph LR
COMMON["family-menu-common"]
INFRA["family-menu-infrastructure"]
BUSINESS["family-menu-business"]
SYSTEM["family-menu-system"]
WEB["family-menu-web"]
BUSINESS --> COMMON
BUSINESS --> INFRA
SYSTEM --> COMMON
SYSTEM --> INFRA
WEB --> BUSINESS
WEB --> COMMON
```

**图示来源**
- [family-menu-business/pom.xml:21-37](file://family-menu-business/pom.xml#L21-L37)
- [family-menu-system/pom.xml:21-37](file://family-menu-system/pom.xml#L21-L37)
- [family-menu-common/pom.xml:21-28](file://family-menu-common/pom.xml#L21-L28)

**章节来源**
- [family-menu-business/pom.xml:1-40](file://family-menu-business/pom.xml#L1-L40)
- [family-menu-system/pom.xml:1-40](file://family-menu-system/pom.xml#L1-L40)
- [family-menu-common/pom.xml:1-30](file://family-menu-common/pom.xml#L1-L30)

## 性能考虑
- 分页查询：使用 PageResult 统一分页返回，避免全量拉取。
- 批量操作：购物清单与菜单生成的批量写入使用事务批处理，减少往返开销。
- 缓存策略：热点数据（如菜谱标签、常用食材）可引入缓存层降低数据库压力。
- 索引设计：为高频查询字段（家庭ID、日期维度、任务状态）建立索引。
- 连接池与超时：合理配置连接池大小与超时时间，避免长事务阻塞。

[本节为通用指导，不直接分析具体文件]

## 故障排查指南
- 常见错误码：参考 ErrorCode 中的错误码定义，定位用户、家庭、菜谱、菜单、购物、任务相关异常。
- 异常类型：使用 BusinessException 携带 code 与 message，便于前端展示与日志追踪。
- 日志建议：在关键业务节点输出上下文（家庭ID、用户ID、任务ID），配合错误码快速定位问题。
- 回滚策略：事务边界内的写操作失败应自动回滚，确保数据一致性。

**章节来源**
- [BusinessException.java](file://family-menu-common/src/main/java/com/familymenu/common/exception/BusinessException.java)
- [ErrorCode.java](file://family-menu-common/src/main/java/com/familymenu/common/exception/ErrorCode.java)

## 结论
family-menu-business 模块以清晰的领域分层与统一的异常/响应体系，支撑用户、家庭、菜谱、菜单、购物与任务等核心业务。通过事务管理、业务规则验证与集成模式，保障数据一致性与可扩展性。建议在后续迭代中完善缓存策略与索引设计，进一步提升性能与稳定性。

[本节为总结性内容，不直接分析具体文件]

## 附录
- API 响应与分页：
  - Result：统一响应体，包含 code、message、data。
  - PageResult：分页结果封装，包含 list、total、page、size。
- 常量与规范：
  - ApiConstants：API 路径与常量定义。

**章节来源**
- [Result.java](file://family-menu-common/src/main/java/com/familymenu/common/api/Result.java)
- [PageResult.java](file://family-menu-common/src/main/java/com/familymenu/common/api/PageResult.java)
- [ApiConstants.java](file://family-menu-common/src/main/java/com/familymenu/common/constant/ApiConstants.java)