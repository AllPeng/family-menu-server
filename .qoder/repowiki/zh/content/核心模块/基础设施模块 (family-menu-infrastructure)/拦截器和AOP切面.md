# 拦截器和AOP切面

<cite>
**本文引用的文件**   
- [MybatisPlusConfig.java](file://family-menu-infrastructure/src/main/java/com/familymenu/infrastructure/config/MybatisPlusConfig.java)
- [GlobalExceptionHandler.java](file://family-menu-web/src/main/java/com/familymenu/web/advice/GlobalExceptionHandler.java)
- [WebMvcConfig.java](file://family-menu-web/src/main/java/com/familymenu/web/config/WebMvcConfig.java)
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
7. [性能考量](#性能考量)
8. [故障排查指南](#故障排查指南)
9. [结论](#结论)
10. [附录](#附录)

## 简介
本文件围绕拦截器与AOP切面能力，系统梳理本项目在以下方面的实现与扩展点：
- MyBatis-Plus 拦截器配置（分页插件）
- Web 层请求处理链与全局异常处理
- 审计日志、数据权限控制、SQL 执行监控的接入位置与扩展方式
- 自定义拦截器开发指南与性能影响评估

## 项目结构
本项目采用分层模块化组织，与拦截器/AOP相关的代码主要位于基础设施层与Web层：
- 基础设施层：MyBatis-Plus 拦截器装配
- Web层：MVC 路径前缀配置、全局异常处理器
- 公共模块：业务异常与错误码定义

```mermaid
graph TB
subgraph "Web层"
MVC["WebMvcConfig<br/>统一接口前缀"]
GHE["GlobalExceptionHandler<br/>全局异常处理"]
end
subgraph "基础设施层"
MP["MybatisPlusConfig<br/>MyBatis-Plus 拦截器装配"]
end
subgraph "公共模块"
BE["BusinessException<br/>业务异常"]
EC["ErrorCode<br/>错误码"]
end
MVC --> GHE
GHE --> BE
GHE --> EC
MP --> |注入到SqlSessionFactory| DB["数据库访问"]
```

**图表来源**
- [WebMvcConfig.java:1-31](file://family-menu-web/src/main/java/com/familymenu/web/config/WebMvcConfig.java#L1-L31)
- [GlobalExceptionHandler.java:1-135](file://family-menu-web/src/main/java/com/familymenu/web/advice/GlobalExceptionHandler.java#L1-L135)
- [MybatisPlusConfig.java:1-34](file://family-menu-infrastructure/src/main/java/com/familymenu/infrastructure/config/MybatisPlusConfig.java#L1-L34)
- [BusinessException.java](file://family-menu-common/src/main/java/com/familymenu/common/exception/BusinessException.java)
- [ErrorCode.java](file://family-menu-common/src/main/java/com/familymenu/common/exception/ErrorCode.java)

**章节来源**
- [WebMvcConfig.java:1-31](file://family-menu-web/src/main/java/com/familymenu/web/config/WebMvcConfig.java#L1-L31)
- [GlobalExceptionHandler.java:1-135](file://family-menu-web/src/main/java/com/familymenu/web/advice/GlobalExceptionHandler.java#L1-L135)
- [MybatisPlusConfig.java:1-34](file://family-menu-infrastructure/src/main/java/com/familymenu/infrastructure/config/MybatisPlusConfig.java#L1-L34)

## 核心组件
- MyBatis-Plus 拦截器装配：通过 MybatisPlusInterceptor 注册 PaginationInnerInterceptor，并设置最大分页条数限制。
- 全局异常处理：使用 @RestControllerAdvice 集中捕获各类异常，统一返回 Result 响应体，便于前端一致化处理。
- Web MVC 基础配置：为 Controller 统一添加 /api/v1 前缀，避免对非业务 Controller 产生影响。

**章节来源**
- [MybatisPlusConfig.java:1-34](file://family-menu-infrastructure/src/main/java/com/familymenu/infrastructure/config/MybatisPlusConfig.java#L1-L34)
- [GlobalExceptionHandler.java:1-135](file://family-menu-web/src/main/java/com/familymenu/web/advice/GlobalExceptionHandler.java#L1-L135)
- [WebMvcConfig.java:1-31](file://family-menu-web/src/main/java/com/familymenu/web/config/WebMvcConfig.java#L1-L31)

## 架构总览
下图展示一次典型HTTP请求从进入Spring MVC到最终返回响应的流程，以及异常如何被全局处理器捕获并转换为统一结果对象。

```mermaid
sequenceDiagram
participant Client as "客户端"
participant MVC as "Spring MVC"
participant Controller as "业务Controller"
participant Service as "业务Service"
participant MP as "MyBatis-Plus拦截器"
participant DB as "数据库"
participant GHE as "全局异常处理器"
Client->>MVC : HTTP 请求
MVC->>Controller : 路由分发
Controller->>Service : 调用业务方法
Service->>MP : 执行Mapper查询
MP->>DB : 生成并执行SQL
DB-->>MP : 返回结果
MP-->>Service : 返回数据
Service-->>Controller : 业务结果
Controller-->>Client : 返回Result
Note over GHE,Client : 若发生异常，由GHE统一捕获并返回Result
```

**图表来源**
- [WebMvcConfig.java:1-31](file://family-menu-web/src/main/java/com/familymenu/web/config/WebMvcConfig.java#L1-L31)
- [GlobalExceptionHandler.java:1-135](file://family-menu-web/src/main/java/com/familymenu/web/advice/GlobalExceptionHandler.java#L1-L135)
- [MybatisPlusConfig.java:1-34](file://family-menu-infrastructure/src/main/java/com/familymenu/infrastructure/config/MybatisPlusConfig.java#L1-L34)

## 详细组件分析

### MyBatis-Plus 拦截器配置
- 作用：装配 MybatisPlusInterceptor，并注册分页插件 PaginationInnerInterceptor，限制单次分页最大条数，防止大查询导致内存压力。
- 关键点：
  - 通过 Bean 暴露拦截器实例，交由框架自动注入到 SqlSessionFactory。
  - 设置 DbType.MYSQL 方言，确保分页SQL正确生成。
  - 设置最大分页上限，作为安全边界。

```mermaid
classDiagram
class MybatisPlusConfig {
+mybatisPlusInterceptor() MybatisPlusInterceptor
-MAX_PAGE_LIMIT long
}
class MybatisPlusInterceptor {
+addInnerInterceptor(interceptor) void
}
class PaginationInnerInterceptor {
+setMaxLimit(limit) void
}
MybatisPlusConfig --> MybatisPlusInterceptor : "创建并配置"
MybatisPlusInterceptor --> PaginationInnerInterceptor : "注册分页插件"
```

**图表来源**
- [MybatisPlusConfig.java:1-34](file://family-menu-infrastructure/src/main/java/com/familymenu/infrastructure/config/MybatisPlusConfig.java#L1-L34)

**章节来源**
- [MybatisPlusConfig.java:1-34](file://family-menu-infrastructure/src/main/java/com/familymenu/infrastructure/config/MybatisPlusConfig.java#L1-L34)

### 请求拦截器与MVC链路
- 当前项目在 WebMvcConfig 中实现了统一的接口前缀策略，未直接注册自定义 HandlerInterceptor。
- 如需增加请求级横切逻辑（如鉴权、审计日志），可在该配置类中新增拦截器注册，或在现有基础上扩展。

```mermaid
flowchart TD
Start(["请求进入"]) --> Prefix["应用/api/v1前缀匹配"]
Prefix --> Dispatch["Spring MVC 分发到Controller"]
Dispatch --> Business["执行业务逻辑"]
Business --> Return["返回Result响应"]
Return --> End(["结束"])
```

[此图为概念性流程图，不映射具体源码文件]

**章节来源**
- [WebMvcConfig.java:1-31](file://family-menu-web/src/main/java/com/familymenu/web/config/WebMvcConfig.java#L1-L31)

### 全局异常处理
- 作用：集中捕获业务异常、参数校验异常、类型转换异常、缺失参数、JSON解析失败、方法不支持、资源不存在等，统一封装为 Result 响应。
- 特点：
  - 使用 @RestControllerAdvice 声明全局增强。
  - 针对多种 Spring 内置异常分别处理，保证错误信息可读性与一致性。
  - 未知异常兜底记录日志并返回系统错误码。

```mermaid
flowchart TD
Entry(["异常抛出"]) --> Catch{"异常类型判断"}
Catch --> |业务异常| Biz["返回业务错误码+消息"]
Catch --> |参数校验| Param["收集字段错误并返回"]
Catch --> |类型不匹配| Type["返回参数类型错误"]
Catch --> |缺少参数| Missing["返回缺少必填参数"]
Catch --> |JSON解析| JSON["返回请求体格式错误"]
Catch --> |方法不支持| Method["返回不支持的方法"]
Catch --> |资源不存在| NotFound["返回资源不存在"]
Catch --> |其他| System["记录日志并返回系统错误"]
Biz --> Out(["统一Result响应"])
Param --> Out
Type --> Out
Missing --> Out
JSON --> Out
Method --> Out
NotFound --> Out
System --> Out
```

**图表来源**
- [GlobalExceptionHandler.java:1-135](file://family-menu-web/src/main/java/com/familymenu/web/advice/GlobalExceptionHandler.java#L1-L135)

**章节来源**
- [GlobalExceptionHandler.java:1-135](file://family-menu-web/src/main/java/com/familymenu/web/advice/GlobalExceptionHandler.java#L1-L135)
- [BusinessException.java](file://family-menu-common/src/main/java/com/familymenu/common/exception/BusinessException.java)
- [ErrorCode.java](file://family-menu-common/src/main/java/com/familymenu/common/exception/ErrorCode.java)

### 审计日志记录、数据权限控制与SQL执行监控
- 审计日志记录：
  - 建议在Web层新增 HandlerInterceptor 或 AOP 切面，在请求进入与返回时记录操作人、时间、URI、耗时等。
  - 可结合全局异常处理器，将失败请求一并记录，便于问题回溯。
- 数据权限控制：
  - 建议通过 MyBatis-Plus 的 InnerInterceptor 扩展点，在 SQL 执行前注入租户/部门等过滤条件，实现数据隔离。
  - 也可在 Service 层以注解+AOP的方式，根据用户上下文动态拼装查询条件。
- SQL执行监控：
  - 可通过 MyBatis-Plus 的 InnerInterceptor 或第三方插件（如 P6Spy）进行SQL打印与慢查询统计。
  - 结合日志框架输出关键指标（耗时、语句、参数），用于性能分析与优化。

[本节为通用指导，不直接分析具体源码文件]

### 自定义拦截器开发指南
- 在 WebMvcConfig 中注册自定义 HandlerInterceptor，实现 preHandle/postHandle/afterCompletion 钩子。
- 在 MybatisPlusConfig 中注册自定义 InnerInterceptor，实现 SQL 改写、审计、限流等功能。
- 在全局异常处理器中补充自定义业务异常的捕获与日志记录。

[本节为通用指导，不直接分析具体源码文件]

## 依赖关系分析
- WebMvcConfig 负责统一接口前缀，影响所有带 @RestController 的业务控制器。
- GlobalExceptionHandler 依赖 BusinessException 与 ErrorCode，提供统一错误响应。
- MybatisPlusConfig 通过 MybatisPlusInterceptor 与 PaginationInnerInterceptor 组合，影响所有基于 MyBatis-Plus 的数据访问。

```mermaid
graph LR
MVC["WebMvcConfig"] --> Ctl["业务Controller"]
GHE["GlobalExceptionHandler"] --> BE["BusinessException"]
GHE --> EC["ErrorCode"]
MP["MybatisPlusConfig"] --> MPI["MybatisPlusInterceptor"]
MPI --> PSI["PaginationInnerInterceptor"]
```

**图表来源**
- [WebMvcConfig.java:1-31](file://family-menu-web/src/main/java/com/familymenu/web/config/WebMvcConfig.java#L1-L31)
- [GlobalExceptionHandler.java:1-135](file://family-menu-web/src/main/java/com/familymenu/web/advice/GlobalExceptionHandler.java#L1-L135)
- [MybatisPlusConfig.java:1-34](file://family-menu-infrastructure/src/main/java/com/familymenu/infrastructure/config/MybatisPlusConfig.java#L1-L34)

**章节来源**
- [WebMvcConfig.java:1-31](file://family-menu-web/src/main/java/com/familymenu/web/config/WebMvcConfig.java#L1-L31)
- [GlobalExceptionHandler.java:1-135](file://family-menu-web/src/main/java/com/familymenu/web/advice/GlobalExceptionHandler.java#L1-L135)
- [MybatisPlusConfig.java:1-34](file://family-menu-infrastructure/src/main/java/com/familymenu/infrastructure/config/MybatisPlusConfig.java#L1-L34)

## 性能考量
- 分页上限保护：通过设置最大分页条数，避免一次性拉取过多数据造成内存压力与数据库负载上升。
- 异常处理开销：全局异常处理器会进行日志记录与字符串拼接，建议在高频路径上避免复杂计算，必要时对日志级别进行分级控制。
- 拦截器链开销：新增拦截器会增加请求处理链路长度，应尽量减少同步阻塞操作，必要时异步化。
- SQL监控成本：开启SQL打印与慢查询统计会带来额外I/O与CPU开销，生产环境建议按需开启并采样。

[本节为通用指导，不直接分析具体源码文件]

## 故障排查指南
- 参数校验失败：检查 @Valid/@NotNull 等约束注解与消息绑定，确认错误信息拼接逻辑是否包含字段名与默认消息。
- 请求体解析失败：核对 Content-Type 与 JSON 结构，确认反序列化配置是否正确。
- 方法不支持/资源不存在：检查路由前缀与方法映射，确认静态资源路径与API前缀是否冲突。
- 业务异常：定位抛出点，查看错误码与消息是否合理，必要时补充更详细的上下文日志。

**章节来源**
- [GlobalExceptionHandler.java:1-135](file://family-menu-web/src/main/java/com/familymenu/web/advice/GlobalExceptionHandler.java#L1-L135)

## 结论
本项目已具备基础的拦截器与AOP能力：
- MyBatis-Plus 分页拦截器已启用并提供安全上限；
- 全局异常处理器统一了错误响应格式；
- Web MVC 统一了接口前缀策略。

在此基础上，可按需扩展审计日志、数据权限与SQL监控等横切关注点，并通过自定义拦截器与 InnerInterceptor 实现灵活的能力叠加。

## 附录
- 扩展建议清单：
  - 在 WebMvcConfig 中注册审计与鉴权拦截器
  - 在 MybatisPlusConfig 中注册数据权限与SQL监控拦截器
  - 在全局异常处理器中完善自定义业务异常与告警上报

[本节为通用指导，不直接分析具体源码文件]