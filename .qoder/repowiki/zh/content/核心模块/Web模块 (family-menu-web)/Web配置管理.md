# Web配置管理

<cite>
**本文引用的文件**   
- [WebMvcConfig.java](file://family-menu-web/src/main/java/com/familymenu/web/config/WebMvcConfig.java)
- [OpenApiConfig.java](file://family-menu-web/src/main/java/com/familymenu/web/config/OpenApiConfig.java)
- [GlobalExceptionHandler.java](file://family-menu-web/src/main/java/com/familymenu/web/advice/GlobalExceptionHandler.java)
- [ApiConstants.java](file://family-menu-common/src/main/java/com/familymenu/common/constant/ApiConstants.java)
- [application.yml](file://family-menu-app/src/main/resources/application.yml)
- [pom.xml（web 模块）](file://family-menu-web/pom.xml)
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
本文聚焦 Family Menu Server 的 Web 层配置管理，围绕 Spring Web MVC、跨域（CORS）、拦截器、序列化与安全等关键维度进行系统化说明。当前仓库在 web 模块中提供了统一的接口前缀、接口文档（SpringDoc/Swagger）与全局异常处理；安全与 JWT 过滤器尚未在该模块中实现，本文给出扩展建议与环境变量管理、生产优化策略，帮助快速落地企业级 Web 配置。

## 项目结构
- Web 模块负责对外暴露 REST API，包含：
  - Web MVC 基础配置：统一接口前缀、包范围限定
  - OpenAPI/Swagger 文档配置
  - 全局异常处理器：统一错误响应格式
- 公共常量定义接口前缀，便于集中维护
- 应用启动与运行环境通过 application.yml 管理端口、Profile、日志级别等

```mermaid
graph TB
A["Web 模块<br/>family-menu-web"] --> B["Web MVC 配置<br/>WebMvcConfig"]
A --> C["接口文档配置<br/>OpenApiConfig"]
A --> D["全局异常处理<br/>GlobalExceptionHandler"]
E["公共常量<br/>ApiConstants"] --> B
F["应用配置<br/>application.yml"] --> A
```

**图表来源** 
- [WebMvcConfig.java:1-31](file://family-menu-web/src/main/java/com/familymenu/web/config/WebMvcConfig.java#L1-L31)
- [OpenApiConfig.java:1-27](file://family-menu-web/src/main/java/com/familymenu/web/config/OpenApiConfig.java#L1-L27)
- [GlobalExceptionHandler.java:1-135](file://family-menu-web/src/main/java/com/familymenu/web/advice/GlobalExceptionHandler.java#L1-L135)
- [ApiConstants.java:1-16](file://family-menu-common/src/main/java/com/familymenu/common/constant/ApiConstants.java#L1-L16)
- [application.yml:1-24](file://family-menu-app/src/main/resources/application.yml#L1-L24)

**章节来源**
- [WebMvcConfig.java:1-31](file://family-menu-web/src/main/java/com/familymenu/web/config/WebMvcConfig.java#L1-L31)
- [OpenApiConfig.java:1-27](file://family-menu-web/src/main/java/com/familymenu/web/config/OpenApiConfig.java#L1-L27)
- [GlobalExceptionHandler.java:1-135](file://family-menu-web/src/main/java/com/familymenu/web/advice/GlobalExceptionHandler.java#L1-L135)
- [ApiConstants.java:1-16](file://family-menu-common/src/main/java/com/familymenu/common/constant/ApiConstants.java#L1-L16)
- [application.yml:1-24](file://family-menu-app/src/main/resources/application.yml#L1-L24)

## 核心组件
- Web MVC 配置：为业务 Controller 统一添加 /api/v1 前缀，并通过包名限定避免影响第三方框架自带的 Controller
- OpenAPI/Swagger 配置：提供文档标题、描述、版本及联系人信息，默认访问 /swagger-ui.html 与 /v3/api-docs
- 全局异常处理器：将常见校验、解析、方法不支持、资源不存在等异常统一转换为 Result 响应体，HTTP 状态码保持 200，由 code 表达业务结果
- 接口前缀常量：集中定义 API 前缀，便于前后端一致约定

**章节来源**
- [WebMvcConfig.java:1-31](file://family-menu-web/src/main/java/com/familymenu/web/config/WebMvcConfig.java#L1-L31)
- [OpenApiConfig.java:1-27](file://family-menu-web/src/main/java/com/familymenu/web/config/OpenApiConfig.java#L1-L27)
- [GlobalExceptionHandler.java:1-135](file://family-menu-web/src/main/java/com/familymenu/web/advice/GlobalExceptionHandler.java#L1-L135)
- [ApiConstants.java:1-16](file://family-menu-common/src/main/java/com/familymenu/common/constant/ApiConstants.java#L1-L16)

## 架构总览
下图展示 Web 层请求从进入 Spring MVC 到返回统一响应的关键路径，包括接口前缀、文档访问与异常处理。

```mermaid
sequenceDiagram
participant Client as "客户端"
participant Dispatcher as "DispatcherServlet"
participant MVC as "WebMvcConfig(路径前缀)"
participant Doc as "OpenApiConfig(文档)"
participant Handler as "Controller 处理器"
participant Advice as "GlobalExceptionHandler"
Client->>Dispatcher : "HTTP 请求"
Dispatcher->>MVC : "匹配路径并应用 /api/v1 前缀"
alt 访问文档
Dispatcher->>Doc : "/swagger-ui.html 或 /v3/api-docs"
Doc-->>Client : "文档页面或 JSON"
else 业务接口
Dispatcher->>Handler : "路由到 Controller"
Handler-->>Dispatcher : "业务结果或抛出异常"
alt 发生异常
Dispatcher->>Advice : "捕获异常"
Advice-->>Client : "统一 Result 响应"
else 正常返回
Dispatcher-->>Client : "JSON 响应"
end
end
```

**图表来源** 
- [WebMvcConfig.java:1-31](file://family-menu-web/src/main/java/com/familymenu/web/config/WebMvcConfig.java#L1-L31)
- [OpenApiConfig.java:1-27](file://family-menu-web/src/main/java/com/familymenu/web/config/OpenApiConfig.java#L1-L27)
- [GlobalExceptionHandler.java:1-135](file://family-menu-web/src/main/java/com/familymenu/web/advice/GlobalExceptionHandler.java#L1-L135)

## 详细组件分析

### Web MVC 配置（接口前缀与包范围）
- 目标：为所有业务 Controller 统一增加 /api/v1 前缀，同时排除第三方框架自带 Controller
- 机制：通过 PathMatchConfigurer.addPathPrefix 结合包名前缀判断，仅对 com.familymenu.web.controller 下的 @RestController 生效
- 优点：避免重复编写前缀注解，降低耦合，提升一致性

```mermaid
flowchart TD
Start(["入口：请求到达"]) --> Check["是否命中 /api/v1 前缀?"]
Check --> |是| Match["匹配到业务 Controller"]
Check --> |否| Next["交由其他处理器或返回 404"]
Match --> End(["继续处理"])
Next --> End
```

**图表来源** 
- [WebMvcConfig.java:1-31](file://family-menu-web/src/main/java/com/familymenu/web/config/WebMvcConfig.java#L1-L31)
- [ApiConstants.java:1-16](file://family-menu-common/src/main/java/com/familymenu/common/constant/ApiConstants.java#L1-L16)

**章节来源**
- [WebMvcConfig.java:1-31](file://family-menu-web/src/main/java/com/familymenu/web/config/WebMvcConfig.java#L1-L31)
- [ApiConstants.java:1-16](file://family-menu-common/src/main/java/com/familymenu/common/constant/ApiConstants.java#L1-L16)

### 接口文档（SpringDoc/Swagger）配置
- 目标：提供 OpenAPI 元数据，便于生成 UI 文档与 JSON 规范
- 行为：注册 OpenAPI Bean，设置标题、描述、版本与联系人
- 访问地址：/swagger-ui.html（UI），/v3/api-docs（JSON）

```mermaid
classDiagram
class OpenApiConfig {
+familyMenuOpenApi() OpenAPI
}
class OpenAPI {
+info Info
}
class Info {
+title string
+description string
+version string
+contact Contact
}
class Contact {
+name string
}
OpenApiConfig --> OpenAPI : "创建并返回"
OpenAPI --> Info : "包含"
Info --> Contact : "包含"
```

**图表来源** 
- [OpenApiConfig.java:1-27](file://family-menu-web/src/main/java/com/familymenu/web/config/OpenApiConfig.java#L1-L27)

**章节来源**
- [OpenApiConfig.java:1-27](file://family-menu-web/src/main/java/com/familymenu/web/config/OpenApiConfig.java#L1-L27)

### 全局异常处理器
- 目标：统一异常到 Result 响应，HTTP 状态码保持 200，前端按 code 判断业务结果
- 覆盖场景：业务异常、参数校验（@RequestBody/@Valid、表单绑定、约束注解）、类型转换失败、缺少必填参数、请求体解析失败、方法不支持、资源不存在、未知系统异常兜底
- 输出：Result.fail(code, message)，便于前端统一拦截

```mermaid
flowchart TD
Entry(["异常发生"]) --> Type{"异常类型?"}
Type --> |BusinessException| Biz["记录警告日志<br/>返回业务错误码"]
Type --> |MethodArgumentNotValidException| ValidBody["收集字段错误<br/>返回参数校验错误"]
Type --> |BindException| Bind["收集消息源错误<br/>返回参数校验错误"]
Type --> |ConstraintViolationException| Constraint["收集约束消息<br/>返回参数校验错误"]
Type --> |MethodArgumentTypeMismatchException| TypeErr["记录警告日志<br/>返回参数类型错误"]
Type --> |MissingServletRequestParameterException| Missing["记录警告日志<br/>返回缺少必填参数"]
Type --> |HttpMessageNotReadableException| ParseErr["记录警告日志<br/>返回请求体格式错误"]
Type --> |HttpRequestMethodNotSupportedException| MethodErr["记录警告日志<br/>返回方法不支持"]
Type --> |NoResourceFoundException| NotFound["记录警告日志<br/>返回资源不存在"]
Type --> |Exception| Unknown["记录错误日志<br/>返回系统错误"]
Biz --> Exit(["统一 Result 响应"])
ValidBody --> Exit
Bind --> Exit
Constraint --> Exit
TypeErr --> Exit
Missing --> Exit
ParseErr --> Exit
MethodErr --> Exit
NotFound --> Exit
Unknown --> Exit
```

**图表来源** 
- [GlobalExceptionHandler.java:1-135](file://family-menu-web/src/main/java/com/familymenu/web/advice/GlobalExceptionHandler.java#L1-L135)

**章节来源**
- [GlobalExceptionHandler.java:1-135](file://family-menu-web/src/main/java/com/familymenu/web/advice/GlobalExceptionHandler.java#L1-L135)

### 跨域配置（CORS）
- 现状：当前代码库未提供显式的 CORS 配置类
- 建议方案：
  - 使用 WebMvcConfigurer 的 addCorsMappings 方法注册全局跨域规则
  - 针对特定路径白名单放行，限制允许的来源、方法与头
  - 生产环境严格限制 allowedOrigins，避免使用通配符
- 环境变量：
  - 允许的来源列表、允许的头部与方法可通过环境变量注入，便于不同环境差异化配置

[本节为概念性说明，不直接分析具体文件]

### 拦截器配置
- 现状：当前代码库未提供自定义拦截器注册
- 建议方案：
  - 实现 HandlerInterceptor，用于鉴权、审计、限流等横切关注点
  - 在 WebMvcConfigurer 的 addInterceptors 中注册，指定拦截路径与排除路径
  - 与全局异常处理器配合，确保拦截阶段抛出的异常也能被统一处理

[本节为概念性说明，不直接分析具体文件]

### 序列化配置
- 现状：当前代码库未提供自定义 Jackson 序列化配置
- 建议方案：
  - 自定义 ObjectMapper 或 Jackson2ObjectMapperBuilderCustomizer，统一日期格式、时区、空值处理、忽略未知字段等
  - 与全局异常处理器协同，保证错误响应体的序列化一致性
  - 生产环境关闭调试字段、禁用懒加载导致的 N+O 问题

[本节为概念性说明，不直接分析具体文件]

### 安全配置与 JWT 认证过滤器
- 现状：当前代码库未提供 Spring Security 或 JWT 过滤器配置
- 建议方案：
  - 引入 spring-boot-starter-security，启用基于 URL 的安全策略
  - 自定义 OncePerRequestFilter 作为 JWT 过滤器，解析 Authorization 头中的 Token，校验签名与过期时间
  - 将已认证的 Principal 注入到 SecurityContext，供后续鉴权使用
  - 与 Web MVC 前缀结合，仅对 /api/** 启用鉴权，静态资源与文档可放行
  - 环境变量管理：JWT 密钥、Token 有效期、刷新策略等通过环境变量注入，避免硬编码

[本节为概念性说明，不直接分析具体文件]

## 依赖关系分析
- Web 模块依赖 springdoc-openapi-starter-webmvc-ui，用于接口文档
- 依赖 spring-boot-starter-web 与 validation，支持 MVC 与参数校验
- 公共常量 ApiConstants 被 WebMvcConfig 引用，统一管理接口前缀

```mermaid
graph LR
POM["pom.xml(web 模块)"] --> DOC["springdoc-openapi-starter-webmvc-ui"]
POM --> WEB["spring-boot-starter-web"]
POM --> VAL["spring-boot-starter-validation"]
MVC["WebMvcConfig"] --> CONST["ApiConstants.API_PREFIX"]
```

**图表来源** 
- [pom.xml（web 模块）:1-72](file://family-menu-web/pom.xml#L1-L72)
- [WebMvcConfig.java:1-31](file://family-menu-web/src/main/java/com/familymenu/web/config/WebMvcConfig.java#L1-L31)
- [ApiConstants.java:1-16](file://family-menu-common/src/main/java/com/familymenu/common/constant/ApiConstants.java#L1-L16)

**章节来源**
- [pom.xml（web 模块）:1-72](file://family-menu-web/pom.xml#L1-L72)
- [WebMvcConfig.java:1-31](file://family-menu-web/src/main/java/com/familymenu/web/config/WebMvcConfig.java#L1-L31)
- [ApiConstants.java:1-16](file://family-menu-common/src/main/java/com/familymenu/common/constant/ApiConstants.java#L1-L16)

## 性能考虑
- 接口前缀与包范围限定可减少不必要的匹配开销
- 全局异常处理器应尽量避免在高频路径上执行复杂逻辑，日志级别按需调整
- 文档访问在生产环境建议关闭或限制访问，减少额外资源消耗
- 建议在后续引入缓存、分页与连接池优化，结合 MyBatis-Plus 分页插件控制单次查询量

[本节为通用指导，不直接分析具体文件]

## 故障排查指南
- 常见问题：
  - 接口无法访问：检查是否命中 /api/v1 前缀，确认 Controller 所在包是否为 com.familymenu.web.controller
  - 文档无法打开：确认 springdoc 依赖已引入，访问 /swagger-ui.html 或 /v3/api-docs
  - 参数校验失败：查看全局异常处理器输出的字段错误信息，定位校验注解与消息
  - 请求体解析失败：检查 Content-Type 与 JSON 格式
  - 方法不支持：核对 HTTP 方法与 Controller 映射
  - 资源不存在：确认路径是否正确，是否遗漏前缀
- 日志建议：
  - 全局异常处理器已记录警告/错误日志，结合 logging.level 调整输出级别
  - 生产环境建议将敏感信息脱敏，避免泄露

**章节来源**
- [GlobalExceptionHandler.java:1-135](file://family-menu-web/src/main/java/com/familymenu/web/advice/GlobalExceptionHandler.java#L1-L135)
- [application.yml:1-24](file://family-menu-app/src/main/resources/application.yml#L1-L24)

## 结论
当前 Web 层已具备统一的接口前缀、接口文档与全局异常处理能力，满足基础 REST API 需求。为达到企业级标准，建议补充 CORS、拦截器、序列化与安全（含 JWT 过滤器）配置，并通过环境变量管理敏感信息与差异化配置，结合生产环境的优化策略，提升安全性、可维护性与性能表现。

## 附录

### 环境变量管理与生产环境优化
- 环境变量示例：
  - SERVER_PORT：服务端口
  - SPRING_PROFILES_ACTIVE：激活 Profile（dev/test/prod）
  - CORS_ALLOWED_ORIGINS：允许的跨域来源（生产环境严格限制）
  - JWT_SECRET_KEY：JWT 密钥
  - JWT_EXPIRATION_MS：Token 有效期
- 生产优化建议：
  - 关闭 Swagger UI 或限制访问
  - 收紧 CORS 白名单与允许的头部/方法
  - 调整日志级别，避免过多 INFO 输出
  - 合理设置线程池、连接池与超时参数

**章节来源**
- [application.yml:1-24](file://family-menu-app/src/main/resources/application.yml#L1-L24)