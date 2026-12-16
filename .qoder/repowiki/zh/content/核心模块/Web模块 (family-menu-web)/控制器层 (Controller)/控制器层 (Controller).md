# 控制器层 (Controller)

<cite>
**本文引用的文件**
- [HealthController.java](file://family-menu-web/src/main/java/com/familymenu/web/controller/HealthController.java)
- [GlobalExceptionHandler.java](file://family-menu-web/src/main/java/com/familymenu/web/advice/GlobalExceptionHandler.java)
- [OpenApiConfig.java](file://family-menu-web/src/main/java/com/familymenu/web/config/OpenApiConfig.java)
- [WebMvcConfig.java](file://family-menu-web/src/main/java/com/familymenu/web/config/WebMvcConfig.java)
- [Result.java](file://family-menu-common/src/main/java/com/familymenu/common/api/Result.java)
- [BusinessException.java](file://family-menu-common/src/main/java/com/familymenu/common/exception/BusinessException.java)
- [ApiConstants.java](file://family-menu-common/src/main/java/com/familymenu/common/constant/ApiConstants.java)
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

## 简介
本章节聚焦 Family Menu Server 的 Web 控制器层，说明 RESTful API 控制器的设计模式、HTTP 请求处理方法、参数绑定与验证机制，以及全局异常处理策略。当前仓库中已实现的控制器为健康检查接口；同时提供了统一的接口文档配置、API 前缀统一配置和全局异常处理器，为后续业务模块（用户管理、家庭管理、菜谱管理、菜单规划、购物清单、任务管理）的控制器扩展提供基础能力。

## 项目结构
Web 层位于 family-menu-web 模块，采用分层组织：
- controller：REST 控制器实现
- advice：全局异常处理
- config：MVC 与 OpenAPI 文档配置
- dto/vo：数据传输对象与视图对象（预留）

```mermaid
graph TB
subgraph "Web 层"
C["控制器<br/>HealthController"]
A["全局异常处理<br/>GlobalExceptionHandler"]
CFG1["MVC 配置<br/>WebMvcConfig"]
CFG2["OpenAPI 配置<br/>OpenApiConfig"]
end
subgraph "通用层"
R["统一响应体<br/>Result"]
E["业务异常<br/>BusinessException"]
AC["API 常量<br/>ApiConstants"]
end
C --> R
C --> AC
A --> R
A --> E
CFG1 --> AC
CFG2 --> C
```

图表来源
- [HealthController.java:1-31](file://family-menu-web/src/main/java/com/familymenu/web/controller/HealthController.java#L1-L31)
- [GlobalExceptionHandler.java:1-135](file://family-menu-web/src/main/java/com/familymenu/web/advice/GlobalExceptionHandler.java#L1-L135)
- [OpenApiConfig.java:1-27](file://family-menu-web/src/main/java/com/familymenu/web/config/OpenApiConfig.java#L1-L27)
- [WebMvcConfig.java:1-31](file://family-menu-web/src/main/java/com/familymenu/web/config/WebMvcConfig.java#L1-L31)
- [Result.java](file://family-menu-common/src/main/java/com/familymenu/common/api/Result.java)
- [BusinessException.java](file://family-menu-common/src/main/java/com/familymenu/common/exception/BusinessException.java)
- [ApiConstants.java](file://family-menu-common/src/main/java/com/familymenu/common/constant/ApiConstants.java)

章节来源
- [HealthController.java:1-31](file://family-menu-web/src/main/java/com/familymenu/web/controller/HealthController.java#L1-L31)
- [WebMvcConfig.java:1-31](file://family-menu-web/src/main/java/com/familymenu/web/config/WebMvcConfig.java#L1-L31)
- [OpenApiConfig.java:1-27](file://family-menu-web/src/main/java/com/familymenu/web/config/OpenApiConfig.java#L1-L27)

## 核心组件
- 健康检查控制器：提供应用存活与健康状态查询接口，返回统一响应体 Result。
- 全局异常处理器：将业务异常、参数校验异常、类型转换异常、方法不支持、资源不存在等统一转换为 Result，便于前端一致处理。
- MVC 配置：为业务 Controller 统一添加 /api/v1 前缀，限定包名避免影响框架自带 Controller。
- OpenAPI 配置：启用 SpringDoc，暴露 Swagger UI 与 OpenAPI JSON。
- 统一响应体与业务异常：Result 封装 code/message/data；BusinessException 携带错误码与消息。

章节来源
- [HealthController.java:1-31](file://family-menu-web/src/main/java/com/familymenu/web/controller/HealthController.java#L1-L31)
- [GlobalExceptionHandler.java:1-135](file://family-menu-web/src/main/java/com/familymenu/web/advice/GlobalExceptionHandler.java#L1-L135)
- [WebMvcConfig.java:1-31](file://family-menu-web/src/main/java/com/familymenu/web/config/WebMvcConfig.java#L1-L31)
- [OpenApiConfig.java:1-27](file://family-menu-web/src/main/java/com/familymenu/web/config/OpenApiConfig.java#L1-L27)
- [Result.java](file://family-menu-common/src/main/java/com/familymenu/common/api/Result.java)
- [BusinessException.java](file://family-menu-common/src/main/java/com/familymenu/common/exception/BusinessException.java)

## 架构总览
下图展示一次健康检查请求从客户端到控制器、再到统一响应体的完整流程，并体现全局异常处理的兜底作用。

```mermaid
sequenceDiagram
participant Client as "客户端"
participant MVC as "Spring MVC"
participant Ctrl as "HealthController"
participant Resp as "Result 统一响应体"
participant Ex as "GlobalExceptionHandler"
Client->>MVC : GET /api/v1/health
MVC->>Ctrl : 路由分发
Ctrl->>Resp : 构造成功响应数据
Resp-->>Client : HTTP 200 + {code,message,data}
Note over Client,Ex : 若发生异常，由 GlobalExceptionHandler 统一捕获并返回 Result
```

图表来源
- [HealthController.java:1-31](file://family-menu-web/src/main/java/com/familymenu/web/controller/HealthController.java#L1-L31)
- [GlobalExceptionHandler.java:1-135](file://family-menu-web/src/main/java/com/familymenu/web/advice/GlobalExceptionHandler.java#L1-L135)
- [WebMvcConfig.java:1-31](file://family-menu-web/src/main/java/com/familymenu/web/config/WebMvcConfig.java#L1-L31)

## 详细组件分析

### 健康检查控制器 HealthController
- 职责：提供应用健康检查接口，返回运行状态、应用名称与时间戳。
- 路径与方法：GET /api/v1/health（/api/v1 由 MVC 配置统一注入）。
- 参数与验证：无入参，无需校验。
- 响应格式：使用 Result 包装，data 为键值对映射。
- 文档注解：使用 @Tag 与 @Operation 标注接口分组与摘要，便于 OpenAPI 生成文档。

```mermaid
flowchart TD
Start(["进入 health()"]) --> BuildData["构建 data 映射<br/>status/application/time"]
BuildData --> Wrap["调用 Result.success(data)"]
Wrap --> Return(["返回统一响应体"])
```

图表来源
- [HealthController.java:1-31](file://family-menu-web/src/main/java/com/familymenu/web/controller/HealthController.java#L1-L31)

章节来源
- [HealthController.java:1-31](file://family-menu-web/src/main/java/com/familymenu/web/controller/HealthController.java#L1-L31)

### 全局异常处理器 GlobalExceptionHandler
- 职责：集中捕获并统一格式化各类异常为 Result，保证前端一致的失败处理体验。
- 覆盖场景：
  - 业务异常 BusinessException
  - 请求体参数校验异常 MethodArgumentNotValidException
  - 表单/查询参数绑定校验 BindException
  - 参数约束校验 ConstraintViolationException
  - 参数类型不匹配 MethodArgumentTypeMismatchException
  - 缺少必填参数 MissingServletRequestParameterException
  - 请求体解析失败 HttpMessageNotReadableException
  - 请求方法不支持 HttpRequestMethodNotSupportedException
  - 资源不存在 NoResourceFoundException
  - 未知异常 Exception 兜底
- 日志记录：关键异常均输出 warn/error 日志，便于定位问题。
- 错误码：通过 ErrorCode 枚举或常量进行统一编码（在 common 模块定义）。

```mermaid
flowchart TD
S(["异常发生"]) --> T{"异常类型？"}
T --> |BusinessException| B["记录警告日志<br/>返回 Result.fail(code,message)"]
T --> |MethodArgumentNotValidException| V1["收集字段错误<br/>拼接提示<br/>返回 PARAM_VALIDATION_ERROR"]
T --> |BindException| V2["收集默认消息<br/>拼接提示<br/>返回 PARAM_VALIDATION_ERROR"]
T --> |ConstraintViolationException| V3["收集约束消息<br/>拼接提示<br/>返回 PARAM_VALIDATION_ERROR"]
T --> |MethodArgumentTypeMismatchException| TM["记录警告日志<br/>返回 BAD_REQUEST"]
T --> |MissingServletRequestParameterException| MP["记录警告日志<br/>返回 BAD_REQUEST"]
T --> |HttpMessageNotReadableException| MR["记录警告日志<br/>返回 BAD_REQUEST"]
T --> |HttpRequestMethodNotSupportedException| HM["记录警告日志<br/>返回 METHOD_NOT_ALLOWED"]
T --> |NoResourceFoundException| NF["记录警告日志<br/>返回 NOT_FOUND"]
T --> |其他 Exception| U["记录错误日志<br/>返回 SYSTEM_ERROR"]
B --> E(["结束"])
V1 --> E
V2 --> E
V3 --> E
TM --> E
MP --> E
MR --> E
HM --> E
NF --> E
U --> E
```

图表来源
- [GlobalExceptionHandler.java:1-135](file://family-menu-web/src/main/java/com/familymenu/web/advice/GlobalExceptionHandler.java#L1-L135)

章节来源
- [GlobalExceptionHandler.java:1-135](file://family-menu-web/src/main/java/com/familymenu/web/advice/GlobalExceptionHandler.java#L1-L135)

### MVC 与 OpenAPI 配置
- WebMvcConfig：为 com.familymenu.web.controller 包下的所有 @RestController 统一添加 /api/v1 前缀，避免对框架自带 Controller 产生影响。
- OpenApiConfig：初始化 OpenAPI 元信息（标题、描述、版本、联系人），配合 springdoc-openapi 自动生成接口文档。

```mermaid
classDiagram
class WebMvcConfig {
+configurePathMatch(configurer) void
-WEB_BASE_PACKAGE : String
}
class OpenApiConfig {
+familyMenuOpenApi() OpenAPI
}
class ApiConstants {
+API_PREFIX : String
}
WebMvcConfig --> ApiConstants : "读取 API 前缀"
```

图表来源
- [WebMvcConfig.java:1-31](file://family-menu-web/src/main/java/com/familymenu/web/config/WebMvcConfig.java#L1-L31)
- [OpenApiConfig.java:1-27](file://family-menu-web/src/main/java/com/familymenu/web/config/OpenApiConfig.java#L1-L27)
- [ApiConstants.java](file://family-menu-common/src/main/java/com/familymenu/common/constant/ApiConstants.java)

章节来源
- [WebMvcConfig.java:1-31](file://family-menu-web/src/main/java/com/familymenu/web/config/WebMvcConfig.java#L1-L31)
- [OpenApiConfig.java:1-27](file://family-menu-web/src/main/java/com/familymenu/web/config/OpenApiConfig.java#L1-L27)

### 统一响应体与业务异常
- Result：作为所有接口的标准返回结构，包含 code、message、data，便于前端统一判断与展示。
- BusinessException：业务层抛出的异常，携带错误码与消息，被全局异常处理器捕获后转为 Result.fail(...)。

```mermaid
classDiagram
class Result {
+success(data) Result
+fail(code,message) Result
}
class BusinessException {
+getCode() int
+getMessage() String
}
class GlobalExceptionHandler {
+handleBusinessException(ex) Result
}
GlobalExceptionHandler --> Result : "返回"
GlobalExceptionHandler --> BusinessException : "捕获"
```

图表来源
- [Result.java](file://family-menu-common/src/main/java/com/familymenu/common/api/Result.java)
- [BusinessException.java](file://family-menu-common/src/main/java/com/familymenu/common/exception/BusinessException.java)
- [GlobalExceptionHandler.java:1-135](file://family-menu-web/src/main/java/com/familymenu/web/advice/GlobalExceptionHandler.java#L1-L135)

章节来源
- [Result.java](file://family-menu-common/src/main/java/com/familymenu/common/api/Result.java)
- [BusinessException.java](file://family-menu-common/src/main/java/com/familymenu/common/exception/BusinessException.java)
- [GlobalExceptionHandler.java:1-135](file://family-menu-web/src/main/java/com/familymenu/web/advice/GlobalExceptionHandler.java#L1-L135)

## 依赖关系分析
- 控制器依赖：
  - HealthController 依赖 Result 统一响应体与 ApiConstants 前缀（通过 MVC 配置生效）。
- 异常处理依赖：
  - GlobalExceptionHandler 依赖 Result 与 BusinessException，以及 Spring 提供的多种校验/绑定异常类型。
- 配置依赖：
  - WebMvcConfig 依赖 ApiConstants 以获取 API 前缀。
  - OpenApiConfig 提供 OpenAPI 元信息，供 SpringDoc 使用。

```mermaid
graph LR
HC["HealthController"] --> RES["Result"]
HC --> AC["ApiConstants"]
GHE["GlobalExceptionHandler"] --> RES
GHE --> BE["BusinessException"]
WMC["WebMvcConfig"] --> AC
OAC["OpenApiConfig"] --> HC
```

图表来源
- [HealthController.java:1-31](file://family-menu-web/src/main/java/com/familymenu/web/controller/HealthController.java#L1-L31)
- [GlobalExceptionHandler.java:1-135](file://family-menu-web/src/main/java/com/familymenu/web/advice/GlobalExceptionHandler.java#L1-L135)
- [WebMvcConfig.java:1-31](file://family-menu-web/src/main/java/com/familymenu/web/config/WebMvcConfig.java#L1-L31)
- [OpenApiConfig.java:1-27](file://family-menu-web/src/main/java/com/familymenu/web/config/OpenApiConfig.java#L1-L27)
- [Result.java](file://family-menu-common/src/main/java/com/familymenu/common/api/Result.java)
- [BusinessException.java](file://family-menu-common/src/main/java/com/familymenu/common/exception/BusinessException.java)
- [ApiConstants.java](file://family-menu-common/src/main/java/com/familymenu/common/constant/ApiConstants.java)

章节来源
- [HealthController.java:1-31](file://family-menu-web/src/main/java/com/familymenu/web/controller/HealthController.java#L1-L31)
- [GlobalExceptionHandler.java:1-135](file://family-menu-web/src/main/java/com/familymenu/web/advice/GlobalExceptionHandler.java#L1-L135)
- [WebMvcConfig.java:1-31](file://family-menu-web/src/main/java/com/familymenu/web/config/WebMvcConfig.java#L1-L31)
- [OpenApiConfig.java:1-27](file://family-menu-web/src/main/java/com/familymenu/web/config/OpenApiConfig.java#L1-L27)

## 性能考虑
- 轻量级健康检查：仅返回内存中的简单数据结构，无 I/O 开销，适合高频探测。
- 统一响应体：减少重复封装逻辑，降低序列化成本。
- 全局异常处理：集中日志记录，避免分散 try-catch 带来的额外分支判断。
- 建议优化方向（适用于后续业务控制器）：
  - 合理分页与字段裁剪，减少不必要的数据传输。
  - 热点数据引入缓存（如 Redis）以降低数据库压力。
  - 批量操作合并请求，减少网络往返。
  - 使用异步处理耗时任务，提升吞吐。

[本节为通用指导，不涉及具体文件分析]

## 故障排查指南
- 常见异常与处理：
  - 参数校验失败：查看 MethodArgumentNotValidException、BindException、ConstraintViolationException 的日志与提示信息。
  - 参数类型错误：关注 MethodArgumentTypeMismatchException 的参数名与值。
  - 缺少必填参数：根据 MissingServletRequestParameterException 补充请求参数。
  - 请求体格式错误：检查 JSON 结构与 Content-Type。
  - 方法不支持：核对 HTTP 方法与端点是否匹配。
  - 资源不存在：确认 URL 是否正确，是否遗漏 /api/v1 前缀。
  - 系统未知异常：查看 ERROR 级别日志堆栈，定位根因。
- 调试建议：
  - 开启 DEBUG 日志，观察异常链路。
  - 使用 OpenAPI 文档（/swagger-ui.html）核对接口签名与示例。
  - 结合统一响应体 Result 的 code/message 快速定位失败原因。

章节来源
- [GlobalExceptionHandler.java:1-135](file://family-menu-web/src/main/java/com/familymenu/web/advice/GlobalExceptionHandler.java#L1-L135)
- [OpenApiConfig.java:1-27](file://family-menu-web/src/main/java/com/familymenu/web/config/OpenApiConfig.java#L1-L27)

## 结论
当前 Web 控制器层已具备健康检查接口、统一响应体、全局异常处理、API 前缀与 OpenAPI 文档能力，为后续业务模块（用户、家庭、菜谱、菜单、购物清单、任务）的控制器扩展提供了稳定基础。建议在新增业务控制器时遵循现有模式：使用统一响应体、规范参数校验、完善异常处理与文档注解，并结合缓存与分页等优化手段提升整体性能与可维护性。