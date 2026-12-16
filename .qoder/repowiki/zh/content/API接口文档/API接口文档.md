# API接口文档

<cite>
**本文引用的文件**
- [pom.xml](file://pom.xml)
- [FamilyMenuApplication.java](file://family-menu-app/src/main/java/com/familymenu/app/FamilyMenuApplication.java)
- [family-menu-web/pom.xml](file://family-menu-web/pom.xml)
</cite>

## 目录
1. [简介](#简介)
2. [项目结构](#项目结构)
3. [核心组件](#核心组件)
4. [架构总览](#架构总览)
5. [详细组件分析](#详细组件分析)
6. [依赖分析](#依赖分析)
7. [性能考虑](#性能考虑)
8. [故障排查指南](#故障排查指南)
9. [结论](#结论)
10. [附录](#附录)

## 简介
本文件为 Family Menu Server 的API接口文档，目标是为客户端提供统一的RESTful接口规范说明。当前仓库处于初始化阶段，尚未实现具体Controller与业务逻辑，因此本文以“待实现”的方式给出完整的接口规划、认证流程、版本控制策略、集成指南与调试建议，便于后续开发对齐与快速落地。

## 项目结构
本项目采用多模块Maven工程，分层清晰：
- family-menu-common：公共常量、枚举、异常、通用模型等
- family-menu-infrastructure：基础设施（配置、持久化、Redis、拦截器等）
- family-menu-system：系统管理相关实体、Mapper、服务
- family-menu-business：领域业务（用户、家庭、菜谱、菜单、购物清单、任务）
- family-menu-web：Web层（Controller、DTO/VO、配置、全局异常处理）
- family-menu-app：应用启动入口

```mermaid
graph TB
subgraph "Web层"
WEB["family-menu-web<br/>Controller / DTO / VO"]
end
subgraph "业务层"
BUS["family-menu-business<br/>用户/家庭/菜谱/菜单/购物/任务"]
end
subgraph "系统层"
SYS["family-menu-system<br/>实体/Mapper/Service"]
end
subgraph "基础设施"
INF["family-menu-infrastructure<br/>配置/持久化/Redis/拦截器"]
end
subgraph "公共层"
COM["family-menu-common<br/>常量/枚举/异常/通用模型"]
end
subgraph "应用"
APP["family-menu-app<br/>Spring Boot 启动类"]
end
WEB --> BUS
BUS --> SYS
SYS --> INF
WEB --> INF
WEB --> COM
BUS --> COM
SYS --> COM
APP --> WEB
```

图表来源
- [FamilyMenuApplication.java:13-17](file://family-menu-app/src/main/java/com/familymenu/app/FamilyMenuApplication.java#L13-L17)
- [family-menu-web/pom.xml:21-62](file://family-menu-web/pom.xml#L21-L62)

章节来源
- [FamilyMenuApplication.java:1-20](file://family-menu-app/src/main/java/com/familymenu/app/FamilyMenuApplication.java#L1-L20)
- [family-menu-web/pom.xml:1-65](file://family-menu-web/pom.xml#L1-L65)

## 核心组件
- Web层（family-menu-web）
  - 职责：暴露REST API、参数校验、统一响应封装、OpenAPI/Swagger文档
  - 关键依赖：spring-boot-starter-web、validation、springdoc-openapi
- 业务层（family-menu-business）
  - 职责：用户、家庭、菜谱、菜单、购物清单、任务的领域服务编排
- 系统层（family-menu-system）
  - 职责：实体定义、数据访问（MyBatis-Plus）、基础服务
- 基础设施（family-menu-infrastructure）
  - 职责：数据库连接、Redis缓存、拦截器、全局配置
- 公共层（family-menu-common）
  - 职责：通用模型、错误码、工具方法、常量枚举
- 应用（family-menu-app）
  - 职责：Spring Boot应用启动，扫描包路径

章节来源
- [family-menu-web/pom.xml:21-62](file://family-menu-web/pom.xml#L21-L62)
- [pom.xml:17-24](file://pom.xml#L17-L24)

## 架构总览
整体采用分层架构，Web层通过Spring MVC暴露REST接口，调用业务层服务，业务层使用系统层的数据访问能力，底层由基础设施提供持久化与缓存支持。JWT用于认证鉴权，OpenAPI用于接口文档生成。

```mermaid
sequenceDiagram
participant Client as "客户端"
participant Web as "Web层(Controller)"
participant Biz as "业务层(Service)"
participant Sys as "系统层(Mapper/Entity)"
participant Infra as "基础设施(DB/Redis)"
participant Auth as "认证(JWT)"
Client->>Web : "HTTP请求"
Web->>Auth : "解析/校验JWT"
Auth-->>Web : "用户上下文"
Web->>Biz : "调用业务方法"
Biz->>Sys : "数据访问"
Sys->>Infra : "读写DB/Redis"
Infra-->>Sys : "结果"
Sys-->>Biz : "领域对象"
Biz-->>Web : "业务结果"
Web-->>Client : "JSON响应"
```

图表来源
- [FamilyMenuApplication.java:13-17](file://family-menu-app/src/main/java/com/familymenu/app/FamilyMenuApplication.java#L13-L17)
- [family-menu-web/pom.xml:44-60](file://family-menu-web/pom.xml#L44-L60)

## 详细组件分析

### 认证与授权（JWT）
- 目的：获取JWT令牌并在后续请求中携带，完成身份认证与权限校验
- 端点
  - POST /api/v1/auth/login
    - 请求体：用户名、密码
    - 响应：access_token、refresh_token、expires_in
  - POST /api/v1/auth/refresh
    - 请求体：refresh_token
    - 响应：新的access_token
- 使用方式
  - 在后续请求头中添加 Authorization: Bearer <access_token>
- 安全建议
  - access_token短期有效，refresh_token长期有效
  - 服务端需校验签名与过期时间
  - 敏感操作需结合角色/权限控制

```mermaid
flowchart TD
Start(["开始"]) --> Login["提交登录凭证"]
Login --> Validate{"凭证有效?"}
Validate --> |否| Err["返回401 未认证"]
Validate --> |是| Issue["签发JWT(access/refresh)"]
Issue --> Return["返回令牌与过期时间"]
Return --> Use["后续请求携带Authorization头"]
Use --> Verify{"令牌有效?"}
Verify --> |否| Refresh["调用刷新接口"]
Refresh --> NewToken["获得新access_token"]
NewToken --> Use
Verify --> |是| Proceed["继续业务处理"]
Proceed --> End(["结束"])
Err --> End
```

章节来源
- [pom.xml:68-83](file://pom.xml#L68-L83)

### 用户管理
- 端点
  - GET /api/v1/users/{id}
  - POST /api/v1/users
  - PUT /api/v1/users/{id}
  - DELETE /api/v1/users/{id}
  - GET /api/v1/users?keyword=&page=&size=
- 说明
  - 分页查询支持关键字过滤
  - 创建/更新需校验必填字段
  - 删除为软删除或物理删除（按实现）

### 家庭管理
- 端点
  - POST /api/v1/families
  - GET /api/v1/families/{id}
  - PUT /api/v1/families/{id}
  - DELETE /api/v1/families/{id}
  - GET /api/v1/families?ownerId=&page=&size=
- 说明
  - 家庭与用户存在归属关系
  - 成员邀请与加入流程可在业务层扩展

### 菜谱管理
- 端点
  - POST /api/v1/recipes
  - GET /api/v1/recipes/{id}
  - PUT /api/v1/recipes/{id}
  - DELETE /api/v1/recipes/{id}
  - GET /api/v1/recipes?categoryId=&keyword=&page=&size=
- 说明
  - 支持分类、标签、关键词检索
  - 食材与步骤结构化存储

### 菜单规划
- 端点
  - POST /api/v1/menus
  - GET /api/v1/menus/{id}
  - PUT /api/v1/menus/{id}
  - DELETE /api/v1/menus/{id}
  - GET /api/v1/menus?familyId=&dateFrom=&dateTo=&page=&size=
- 说明
  - 按家庭维度进行周/日菜单规划
  - 可关联菜谱与购物清单

### 购物清单
- 端点
  - POST /api/v1/shopping-lists
  - GET /api/v1/shopping-lists/{id}
  - PUT /api/v1/shopping-lists/{id}
  - DELETE /api/v1/shopping-lists/{id}
  - GET /api/v1/shopping-lists?menuId=&status=&page=&size=
- 说明
  - 状态包括：待购买、已购买、已完成
  - 支持按菜单聚合生成清单

### 任务管理
- 端点
  - POST /api/v1/tasks
  - GET /api/v1/tasks/{id}
  - PUT /api/v1/tasks/{id}
  - DELETE /api/v1/tasks/{id}
  - GET /api/v1/tasks?assigneeId=&status=&dueDate=&page=&size=
- 说明
  - 支持指派、截止日期、优先级
  - 可与家庭、菜单联动

### 统一响应格式
- 成功
  - code: 0
  - message: "success"
  - data: 业务数据
- 失败
  - code: 非0错误码
  - message: 错误信息
  - data: null

### 错误码与状态码
- HTTP状态码
  - 200：成功
  - 400：请求参数错误
  - 401：未认证
  - 403：无权限
  - 404：资源不存在
  - 500：服务器内部错误
- 业务错误码
  - 10001：参数校验失败
  - 10002：认证失败
  - 10003：权限不足
  - 10004：资源不存在
  - 10005：业务规则冲突

### API版本控制与向后兼容
- 版本策略
  - URL前缀包含版本号：/api/v1/...
  - 未来新增功能使用/api/v2/...，旧版本保持兼容
- 兼容性原则
  - 不破坏现有字段语义
  - 新增字段默认可选
  - 废弃字段保留一段时间并提示迁移

### 客户端集成指南与SDK使用说明
- 集成步骤
  - 选择语言SDK或自行封装HTTP客户端
  - 配置BaseURL为 /api/v1
  - 在请求头添加Authorization: Bearer <token>
  - 处理分页参数 page、size
- SDK建议
  - 自动重试与退避策略
  - 统一异常映射到业务错误码
  - 日志记录请求/响应摘要（脱敏）

### API测试工具与调试技巧
- 工具
  - OpenAPI/Swagger UI（已引入依赖）
  - Postman/Newman
  - curl脚本
- 调试技巧
  - 开启DEBUG日志
  - 打印请求ID与耗时
  - 使用Mock服务验证前端联调

## 依赖分析
- Maven模块依赖
  - family-menu-web 依赖 common、business、system
  - 所有模块继承父POM统一管理版本
- 关键第三方依赖
  - Spring Boot 3.x
  - MyBatis-Plus
  - SpringDoc OpenAPI
  - JJWT（JWT）

```mermaid
graph LR
P["父POM<br/>版本管理"] --> W["family-menu-web"]
P --> C["family-menu-common"]
P --> I["family-menu-infrastructure"]
P --> S["family-menu-system"]
P --> B["family-menu-business"]
W --> C
W --> B
W --> S
B --> S
S --> I
C --> I
```

图表来源
- [pom.xml:17-24](file://pom.xml#L17-L24)
- [family-menu-web/pom.xml:21-62](file://family-menu-web/pom.xml#L21-L62)

章节来源
- [pom.xml:1-103](file://pom.xml#L1-L103)
- [family-menu-web/pom.xml:1-65](file://family-menu-web/pom.xml#L1-L65)

## 性能考虑
- 数据库
  - 合理使用索引与分页
  - 避免N+1查询
- 缓存
  - 热点数据使用Redis缓存
  - 合理设置TTL与失效策略
- 接口
  - 限流与熔断（可扩展）
  - 异步处理耗时任务（如邮件通知）

## 故障排查指南
- 常见问题
  - 401未认证：检查JWT是否过期或签名无效
  - 403权限不足：检查用户角色与资源权限
  - 404资源不存在：检查路径与ID是否正确
- 定位方法
  - 查看应用日志与错误堆栈
  - 使用OpenAPI/Swagger验证接口契约
  - 使用Postman/curl复现问题

## 结论
本文提供了Family Menu Server的完整API规划与实施指引，涵盖认证、用户、家庭、菜谱、菜单、购物清单与任务管理等核心能力，并给出版本控制、集成与调试建议。随着各模块逐步实现，可基于OpenAPI自动生成文档并与本文保持一致。

## 附录
- 启动入口
  - 主类：FamilyMenuApplication
  - 扫描包：com.familymenu
- 文档地址
  - 本地运行后访问Swagger UI（由springdoc-openapi提供）

章节来源
- [FamilyMenuApplication.java:13-17](file://family-menu-app/src/main/java/com/familymenu/app/FamilyMenuApplication.java#L13-L17)
- [family-menu-web/pom.xml:56-60](file://family-menu-web/pom.xml#L56-L60)