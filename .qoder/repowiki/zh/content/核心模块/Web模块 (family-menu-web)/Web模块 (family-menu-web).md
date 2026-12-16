# Web模块 (family-menu-web)

<cite>
**本文引用的文件**   
- [pom.xml](file://family-menu-web/pom.xml)
- [GlobalExceptionHandler.java](file://family-menu-web/src/main/java/com/familymenu/web/advice/GlobalExceptionHandler.java)
- [OpenApiConfig.java](file://family-menu-web/src/main/java/com/familymenu/web/config/OpenApiConfig.java)
- [WebMvcConfig.java](file://family-menu-web/src/main/java/com/familymenu/web/config/WebMvcConfig.java)
- [HealthController.java](file://family-menu-web/src/main/java/com/familymenu/web/controller/HealthController.java)
- [Result.java](file://family-menu-common/src/main/java/com/familymenu/common/api/Result.java)
- [BusinessException.java](file://family-menu-common/src/main/java/com/familymenu/common/exception/BusinessException.java)
- [ErrorCode.java](file://family-menu-common/src/main/java/com/familymenu/common/exception/ErrorCode.java)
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
本章节面向 Family Menu Server 的 Web 模块，聚焦 RESTful API 控制器设计、DTO/VO 转换、全局异常处理、Web 配置管理与接口文档生成。该模块基于 Spring Boot + Spring MVC，提供统一的响应封装、参数校验与错误码体系，并通过 OpenAPI/SpringDoc 自动生成接口文档。当前模块已包含健康检查示例控制器、统一前缀配置与全局异常处理器，为后续业务控制器的接入奠定基础。

## 项目结构
Web 模块采用分层组织方式：
- advice：全局异常处理
- config：Web 基础配置（路径前缀、OpenAPI）
- controller：REST 控制器入口
- dto/vo：请求/响应数据传输对象（预留扩展）
- resources：资源文件（预留）

```mermaid
graph TB
subgraph "Web 模块"
A["controller<br/>HealthController"] --> B["advice<br/>GlobalExceptionHandler"]
C["config<br/>WebMvcConfig"] --> A
D["config<br/>OpenApiConfig"] --> A
E["common<br/>Result / ErrorCode / BusinessException"] --> A
E --> B
F["common<br/>ApiConstants"] --> C
end
```

图表来源
- [HealthController.java:1-31](file://family-menu-web/src/main/java/com/familymenu/web/controller/HealthController.java#L1-L31)
- [GlobalExceptionHandler.java:1-135](file://family-menu-web/src/main/java/com/familymenu/web/advice/GlobalExceptionHandler.java#L1-L135)
- [WebMvcConfig.java:1-31](file://family-menu-web/src/main/java/com/familymenu/web/config/WebMvcConfig.java#L1-L31)
- [OpenApiConfig.java:1-27](file://family-menu-web/src/main/java/com/familymenu/web/config/OpenApiConfig.java#L1-L27)
- [Result.java:1-83](file://family-menu-common/src/main/java/com/familymenu/common/api/Result.java#L1-L83)
- [ErrorCode.java:1-67](file://family-menu-common/src/main/java/com/familymenu/common/exception/ErrorCode.java#L1-L67)
- [BusinessException.java:1-31](file://family-menu-common/src/main/java/com/familymenu/common/exception/BusinessException.java#L1-L31)
- [ApiConstants.java:1-16](file://family-menu-common/src/main/java/com/familymenu/common/constant/ApiConstants.java#L1-L16)

章节来源
- [pom.xml:1-72](file://family-menu-web/pom.xml#L1-L72)

## 核心组件
- 统一响应封装 Result：所有接口返回统一结构，包含状态码、消息、数据和时间戳，便于前端统一解析。
- 错误码枚举 ErrorCode：集中管理成功与失败码，规范 HTTP 语义与业务错误码范围。
- 业务异常 BusinessException：业务层抛出的标准异常，携带错误码与消息，由全局异常处理器统一转换。
- 全局异常处理器 GlobalExceptionHandler：捕获常见异常并转换为统一 Result，保证一致的客户端体验。
- Web 配置 WebMvcConfig：为业务 Controller 统一添加 /api/v1 前缀，避免对框架自带 Controller 生效。
- OpenAPI 配置 OpenApiConfig：定义接口文档元信息，配合 springdoc-openapi 生成在线文档。
- 健康检查 HealthController：演示最小可用的 REST 接口，返回应用运行状态。

章节来源
- [Result.java:1-83](file://family-menu-common/src/main/java/com/familymenu/common/api/Result.java#L1-L83)
- [ErrorCode.java:1-67](file://family-menu-common/src/main/java/com/familymenu/common/exception/ErrorCode.java#L1-L67)
- [BusinessException.java:1-31](file://family-menu-common/src/main/java/com/familymenu/common/exception/BusinessException.java#L1-L31)
- [GlobalExceptionHandler.java:1-135](file://family-menu-web/src/main/java/com/familymenu/web/advice/GlobalExceptionHandler.java#L1-L135)
- [WebMvcConfig.java:1-31](file://family-menu-web/src/main/java/com/familymenu/web/config/WebMvcConfig.java#L1-L31)
- [OpenApiConfig.java:1-27](file://family-menu-web/src/main/java/com/familymenu/web/config/OpenApiConfig.java#L1-L27)
- [HealthController.java:1-31](file://family-menu-web/src/main/java/com/familymenu/web/controller/HealthController.java#L1-L31)

## 架构总览
Web 模块作为对外暴露的 HTTP 边界，负责请求路由、参数绑定与校验、统一响应封装和异常收敛。业务逻辑通过依赖注入调用上层模块，Web 层不直接访问持久化层。

```mermaid
sequenceDiagram
participant Client as "客户端"
participant MVC as "Spring MVC"
participant Ctrl as "HealthController"
participant Common as "Result/ErrorCode"
participant Doc as "OpenAPI/Swagger"
Client->>MVC : GET /api/v1/health
MVC->>Ctrl : 路由到控制器方法
Ctrl->>Common : 构建统一响应
Ctrl-->>MVC : Result<Map>
MVC-->>Client : JSON 响应体
Note over Doc,Client : 文档地址 /swagger-ui.html<br/>JSON 文档 /v3/api-docs
```

图表来源
- [HealthController.java:1-31](file://family-menu-web/src/main/java/com/familymenu/web/controller/HealthController.java#L1-L31)
- [Result.java:1-83](file://family-menu-common/src/main/java/com/familymenu/common/api/Result.java#L1-L83)
- [OpenApiConfig.java:1-27](file://family-menu-web/src/main/java/com/familymenu/web/config/OpenApiConfig.java#L1-L27)

## 详细组件分析

### 全局异常处理（GlobalExceptionHandler）
- 职责：将业务异常、参数校验异常、类型转换异常、缺失参数、请求体解析异常、方法不支持、资源不存在等统一转换为 Result。
- 策略：HTTP 状态码统一返回 200，业务结果通过 code/message 表达，便于前端统一拦截。
- 覆盖场景：
  - 业务异常：BusinessException
  - 参数校验：MethodArgumentNotValidException、BindException、ConstraintViolationException
  - 参数类型/缺失：MethodArgumentTypeMismatchException、MissingServletRequestParameterException
  - 请求体格式：HttpMessageNotReadableException
  - 路由与方法：HttpRequestMethodNotSupportedException、NoResourceFoundException
  - 兜底：Exception

```mermaid
flowchart TD
Start(["进入控制器"]) --> Try["执行业务逻辑"]
Try --> Valid{"是否抛出异常?"}
Valid --> |否| Ok["返回 Result.success(data)"]
Valid --> |是| Catch["全局异常处理器捕获"]
Catch --> Type{"异常类型?"}
Type --> |BusinessException| Biz["返回业务错误码与消息"]
Type --> |参数校验类| Param["拼接字段错误信息"]
Type --> |类型/缺失| TypeErr["返回参数类型或必填错误"]
Type --> |请求体解析| Body["返回请求体格式错误"]
Type --> |方法/资源| Route["返回方法不支持或资源不存在"]
Type --> |其他| Sys["返回系统内部错误"]
Biz --> End(["统一 JSON 响应"])
Param --> End
TypeErr --> End
Body --> End
Route --> End
Sys --> End
Ok --> End
```

图表来源
- [GlobalExceptionHandler.java:1-135](file://family-menu-web/src/main/java/com/familymenu/web/advice/GlobalExceptionHandler.java#L1-L135)
- [ErrorCode.java:1-67](file://family-menu-common/src/main/java/com/familymenu/common/exception/ErrorCode.java#L1-L67)

章节来源
- [GlobalExceptionHandler.java:1-135](file://family-menu-web/src/main/java/com/familymenu/web/advice/GlobalExceptionHandler.java#L1-L135)

### Web 配置（WebMvcConfig）
- 目标：为 com.familymenu.web.controller 包下的 @RestController 统一增加 /api/v1 前缀。
- 机制：通过 PathMatchConfigurer.addPathPrefix 限定包名前缀，避免影响框架自带的 Controller。
- 常量：前缀来自 ApiConstants.API_PREFIX。

```mermaid
flowchart TD
A["启动时加载 WebMvcConfig"] --> B["读取 ApiConstants.API_PREFIX"]
B --> C["配置 PathMatchConfigurer"]
C --> D{"Controller 是否位于 web.controller 包?"}
D --> |是| E["添加 /api/v1 前缀"]
D --> |否| F["保持原路径"]
E --> G["生效于后续请求映射"]
F --> G
```

图表来源
- [WebMvcConfig.java:1-31](file://family-menu-web/src/main/java/com/familymenu/web/config/WebMvcConfig.java#L1-L31)
- [ApiConstants.java:1-16](file://family-menu-common/src/main/java/com/familymenu/common/constant/ApiConstants.java#L1-L16)

章节来源
- [WebMvcConfig.java:1-31](file://family-menu-web/src/main/java/com/familymenu/web/config/WebMvcConfig.java#L1-L31)
- [ApiConstants.java:1-16](file://family-menu-common/src/main/java/com/familymenu/common/constant/ApiConstants.java#L1-L16)

### OpenAPI 接口文档（OpenApiConfig）
- 功能：定义 OpenAPI 元信息（标题、描述、版本、联系人），配合 springdoc-openapi 生成在线文档。
- 访问：
  - 文档 UI：/swagger-ui.html
  - OpenAPI JSON：/v3/api-docs

章节来源
- [OpenApiConfig.java:1-27](file://family-menu-web/src/main/java/com/familymenu/web/config/OpenApiConfig.java#L1-L27)

### 健康检查控制器（HealthController）
- 作用：验证应用运行状态，返回统一 Result 包装的数据。
- 注解：使用 @Tag 与 @Operation 标注接口分组与说明，便于在 Swagger 中展示。
- 返回值：Result<Map<String,Object>>，包含 status、application、time 等信息。

```mermaid
sequenceDiagram
participant Client as "客户端"
participant Ctrl as "HealthController"
participant Resp as "Result"
Client->>Ctrl : GET /api/v1/health
Ctrl->>Resp : success(map)
Ctrl-->>Client : {code,message,data,timestamp}
```

图表来源
- [HealthController.java:1-31](file://family-menu-web/src/main/java/com/familymenu/web/controller/HealthController.java#L1-L31)
- [Result.java:1-83](file://family-menu-common/src/main/java/com/familymenu/common/api/Result.java#L1-L83)

章节来源
- [HealthController.java:1-31](file://family-menu-web/src/main/java/com/familymenu/web/controller/HealthController.java#L1-L31)

### DTO/VO 对象转换
- 现状：dto/vo 目录已预留，用于承载请求与响应数据结构，实现与领域模型的解耦。
- 建议实践：
  - 请求侧：使用 DTO 接收参数，结合 Jakarta Validation 注解进行校验。
  - 响应侧：使用 VO 输出，避免泄露敏感字段。
  - 转换层：在 Service 或专门的转换器中进行 DTO↔VO 转换，保持 Controller 简洁。
- 参考：可结合现有 Result 与 ErrorCode 统一封装与错误提示。

[本节为概念性说明，不涉及具体源码文件]

### 安全认证机制
- 现状：Web 模块未内置认证授权逻辑，可通过过滤器/拦截器在基础设施层集成 JWT/OAuth2 等方案。
- 建议实践：
  - 在基础设施层实现鉴权拦截，校验 Token 有效性并注入用户上下文。
  - 在 Controller 中使用注解声明权限要求，结合全局异常处理返回统一错误码。
  - 跨域配置可在 WebMvcConfig 中扩展 CorsRegistry。

[本节为概念性说明，不涉及具体源码文件]

## 依赖关系分析
Web 模块依赖公共模块（统一响应、错误码、常量）、核心业务模块与系统模块，同时引入 Spring Boot Web、Validation 与 SpringDoc。

```mermaid
graph LR
Web["family-menu-web"] --> Common["family-menu-common"]
Web --> Business["family-menu-business"]
Web --> System["family-menu-system"]
Web --> BootWeb["spring-boot-starter-web"]
Web --> Validation["spring-boot-starter-validation"]
Web --> SpringDoc["springdoc-openapi-starter-webmvc-ui"]
```

图表来源
- [pom.xml:1-72](file://family-menu-web/pom.xml#L1-L72)

章节来源
- [pom.xml:1-72](file://family-menu-web/pom.xml#L1-L72)

## 性能考虑
- 统一响应封装：Result 仅包含必要字段，减少序列化开销；时间戳仅在需要时记录。
- 参数校验：优先使用 Bean Validation 注解，避免在业务层重复校验逻辑。
- 日志级别：异常处理中区分 warn/error，避免生产环境过度日志造成 IO 压力。
- 文档生成：OpenAPI 扫描在启动期完成，运行时开销较小；可按需关闭非生产环境的文档端点。
- 前缀匹配：PathMatchConfigurer 限定包名，减少不必要的匹配分支。

[本节为通用指导，不涉及具体源码文件]

## 故障排查指南
- 参数校验失败：检查 @Valid/@Validated 与 DTO 上的约束注解；查看全局异常处理器中的字段错误拼接逻辑。
- 请求体解析失败：确认 Content-Type 与 JSON 结构；检查 HttpMessageNotReadableException 的处理分支。
- 方法不支持/资源不存在：核对 @RequestMapping/@GetMapping 与路径前缀 /api/v1 是否正确。
- 业务异常：确保抛出 BusinessException 并携带正确 ErrorCode，便于前端统一处理。

章节来源
- [GlobalExceptionHandler.java:1-135](file://family-menu-web/src/main/java/com/familymenu/web/advice/GlobalExceptionHandler.java#L1-L135)
- [ErrorCode.java:1-67](file://family-menu-common/src/main/java/com/familymenu/common/exception/ErrorCode.java#L1-L67)
- [BusinessException.java:1-31](file://family-menu-common/src/main/java/com/familymenu/common/exception/BusinessException.java#L1-L31)

## 结论
Web 模块以统一响应、统一错误码与全局异常处理为核心，结合 WebMvc 前缀配置与 OpenAPI 文档能力，为 Family Menu Server 提供了稳定、一致且易用的 HTTP 边界。后续可在该基础上扩展业务控制器、完善 DTO/VO 转换与鉴权机制，形成完整的 RESTful API 体系。