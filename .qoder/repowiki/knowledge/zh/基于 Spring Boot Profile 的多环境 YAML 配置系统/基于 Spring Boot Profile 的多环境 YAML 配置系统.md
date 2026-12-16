---
kind: configuration_system
name: 基于 Spring Boot Profile 的多环境 YAML 配置系统
category: configuration_system
scope:
    - '**'
source_files:
    - family-menu-app/src/main/resources/application.yml
    - family-menu-app/src/main/resources/application-dev.yml
    - family-menu-app/src/main/resources/application-prod.yml
    - family-menu-app/src/main/resources/application-test.yml
    - family-menu-app/src/main/resources/db/migration/V1__init_database.sql
    - docker-compose.yml
---

## 1. 使用的系统与方式

本项目采用 **Spring Boot 原生配置机制**，未引入第三方配置框架（如 Apollo、Nacos、Consul）。配置以 YAML 文件形式存放于 `family-menu-app` 模块的 `src/main/resources` 下，通过 `spring.profiles.active` 实现多环境切换。敏感值通过环境变量占位符注入，数据库版本迁移由 Flyway 驱动。

## 2. 关键文件

- `family-menu-app/src/main/resources/application.yml`：全局基础配置，声明 server port、应用名、激活 profile、MyBatis-Plus mapper 扫描路径与日志级别。
- `family-menu-app/src/main/resources/application-dev.yml`：开发环境，内联 MySQL/Redis 地址与默认密码，开启 Flyway，日志级别 debug。
- `family-menu-app/src/main/resources/application-prod.yml`：生产环境，所有连接信息（DB_URL、DB_USERNAME、DB_PASSWORD、REDIS_HOST、REDIS_PORT、REDIS_PASSWORD）全部来自环境变量。
- `family-menu-app/src/main/resources/application-test.yml`：测试环境，使用 Redis database 1，其余与 prod 类似。
- `family-menu-app/src/main/resources/db/migration/V1__init_database.sql`：Flyway 初始建表脚本。
- `docker-compose.yml`：编排 MySQL 与 Redis 服务，为 dev/test 提供运行时依赖。

## 3. 架构与约定

### 3.1 分层加载顺序

Spring Boot 按以下优先级合并配置（高优先级覆盖低优先级）：

1. `application.yml`（基础配置，始终加载）
2. `application-{profile}.yml`（由 `SPRING_PROFILES_ACTIVE` 决定，默认 `dev`）

`application.yml` 中通过 `${SERVER_PORT:8080}`、`${SPRING_PROFILES_ACTIVE:dev}` 语法提供默认值，允许外部通过环境变量覆盖。

### 3.2 环境划分约定

| 环境 | Profile | 数据源位置 | 日志级别 | 说明 |
| --- | --- | --- | --- | --- |
| 开发 | `dev` | 本地 `localhost:337` | `com.familymenu=debug` | 内联连接串，Flyway 启用 |
| 测试 | `test` | 环境变量 | `com.familymenu=info` | Redis 使用 db 1 |
| 生产 | `prod` | 环境变量 | `warn` | 全部凭据走环境变量 |

### 3.3 敏感值处理规则

- 开发环境：密码使用 `${DB_PASSWORD:12345678}`、`${REDIS_PASSWORD:root}` 形式的占位符，带硬编码默认值便于本地启动。
- 生产/测试环境：`DB_URL`、`DB_USERNAME`、`DB_PASSWORD`、`REDIS_HOST`、`REDIS_PORT`、`REDIS_PASSWORD` 等变量**无默认值**，必须由运行环境（容器、CI、运维平台）注入，否则启动失败。

### 3.4 数据库与缓存配置

- MyBatis-Plus：mapper 扫描路径统一在 `application.yml` 中声明为 `classpath*:/mapper/**/*.xml`，各子模块可放置自己的 mapper XML。
- Flyway：三个 profile 均启用 `flyway.enabled=true`，migration 目录固定为 `classpath:db/migration`，位于 `family-menu-app` 模块下。
- Redis：`spring.data.redis.*` 配置项在各 profile 文件中重复声明 host/port/database/password/timeout，未抽取公共部分。

### 3.5 Java 侧配置

经检查，`family-menu-infrastructure/config` 与 `family-menu-web/config` 均为空目录，项目中**没有**使用 `@Configuration`、`@ConfigurationProperties`、`@Value`、`@Profile` 等注解进行 Java 端配置绑定，所有配置完全通过 YAML + 环境变量完成。

## 4. 观察到的约定与约束

- **约定**：新增环境只需在 `family-menu-app/src/main/resources` 下新增 `application-{env}.yml`，并通过 `-Dspring.profiles.active={env}` 或环境变量 `SPRING_PROFILES_ACTIVE` 激活。
- **约定**：跨环境差异仅体现在 `application-{env}.yml` 中的 `spring.datasource`、`spring.data.redis`、`spring.flyway`、`logging.level` 四个节点；`server.port`、`spring.application.name`、`mybatis-plus`、`logging.level` 的基础值放在 `application.yml`。
- **约束**：生产环境不允许在代码或配置文件里明文写入数据库/Redis 密码，必须通过环境变量注入（`application-prod.yml` 中所有凭据字段均为 `${...}` 占位符）。
- **约束**：Flyway 的 migration 脚本必须放在 `family-menu-app/src/main/resources/db/migration/` 下，命名遵循 `V{version}__description.sql` 格式（当前仅有 `V1__init_database.sql`）。
- **约束**：各 profile 文件中 `spring.data.redis.database` 需显式区分（dev 未指定即 0，test 显式为 1），避免测试数据污染开发库。
- **约束**：项目未使用任何 Java 配置类，若后续需要动态属性读取，应沿用 YAML + `@ConfigurationProperties` 的模式，而非散落的 `@Value`。
