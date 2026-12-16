---
kind: logging_system
name: 基于 Spring Boot 默认 Logback 的日志级别配置
category: logging_system
scope:
    - '**'
source_files:
    - family-menu-app/src/main/resources/application.yml
    - family-menu-app/src/main/resources/application-dev.yml
    - family-menu-app/src/main/resources/application-prod.yml
    - family-menu-app/src/main/resources/application-test.yml
    - pom.xml
---

## 1. 使用的系统/框架

本项目未引入独立的日志框架（如 log4j2、logback 自定义 XML 配置），而是依赖 Spring Boot 3.5 内置的 `spring-boot-starter-logging`（底层为 Logback）。所有日志相关配置集中在 `family-menu-app` 模块的 `application*.yml` 中，通过 Spring Boot 的 `logging.level.*` 属性按包名设置日志级别。

## 2. 关键文件

- `family-menu-app/src/main/resources/application.yml`：全局默认日志级别
- `family-menu-app/src/main/resources/application-dev.yml`：开发环境日志级别覆盖
- `family-menu-app/src/main/resources/application-prod.yml`：生产环境日志级别覆盖
- `family-menu-app/src/main/resources/application-test.yml`：测试环境日志级别覆盖

## 3. 架构与约定

### 3.1 日志级别策略

| Profile | `com.familymenu` | `org.springframework` | 说明 |
|---|---|---|---|
| default (`application.yml`) | `info` | `info` | 基线级别 |
| dev (`application-dev.yml`) | `debug` | 未覆盖，继承 `info` | 业务包降为 debug，便于本地排查 |
| prod (`application-prod.yml`) | `warn` | `warn` | 生产环境仅输出 warn 及以上 |
| test (`application-test.yml`) | `info` | 未覆盖，继承 `info` | 测试环境同 info |

### 3.2 包级粒度

日志级别以 `com.familymenu` 和 `org.springframework` 两个根包为粒度进行控制，没有更细粒度的子包配置。这意味着整个 `com.familymenu` 下的 common/infrastructure/system/business/web/app 各模块共享同一套级别开关。

### 3.3 无业务代码中的日志调用

经扫描全部 Java 源文件，项目中**没有任何** `Logger` / `@Slf4j` / `log.` / `System.out` / `System.err` 等日志输出语句。因此当前仓库处于“仅有日志级别配置、尚未接入业务日志”的状态——日志框架已就绪，但业务层暂未使用。

## 4. 约定与约束

- **约定**：日志级别统一在 `family-menu-app` 模块的 `application*.yml` 中通过 `logging.level` 配置，不单独维护 logback XML 或 log4j2 配置文件。
- **约束**：`com.familymenu` 包是业务日志的唯一受控命名空间；若新增包需要独立日志级别，需显式添加对应的 `logging.level.<包>` 条目。
- **约束**：`org.springframework` 仅在 `application.yml` 与 `application-prod.yml` 中被设置为 `info`/`warn`，其他 profile 继承该值，不应在 dev/test 中意外提升为 debug，以免产生大量框架内部日志。
- **约束**：由于项目未声明任何第三方日志依赖，日志实现由 Spring Boot BOM 锁定（`spring-boot-dependencies`），升级 Spring Boot 版本会连带改变默认日志行为，需在升级时重新确认 `logging.level` 配置是否仍满足预期。

## 5. 结论

该项目采用 Spring Boot 默认的 Logback 日志体系，通过多 profile 的 `logging.level` 属性集中管理日志级别，目前仅完成级别开关配置，尚未在业务代码中实际输出日志。