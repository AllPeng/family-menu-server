# 基础设施模块 (family-menu-infrastructure)

<cite>
**本文档引用的文件**
- [pom.xml](file://family-menu-infrastructure/pom.xml)
- [application.yml](file://family-menu-app/src/main/resources/application.yml)
- [application-dev.yml](file://family-menu-app/src/main/resources/application-dev.yml)
- [V1__init_database.sql](file://family-menu-app/src/main/resources/db/migration/V1__init_database.sql)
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
本章节面向 family-menu-infrastructure 基础设施模块，聚焦于 Spring 配置管理、MyBatis-Plus 持久化配置、Redis 缓存配置、拦截器实现与数据访问层基础设施。文档将说明数据库连接池配置、事务管理、缓存策略、日志记录与监控指标收集，并提供扩展与自定义的实践建议。

## 项目结构
infrastructure 模块采用分层组织方式：
- config：Spring 相关配置（如 MyBatis-Plus、Redis、事务等）
- persistence：持久化相关，包含 handler（类型处理器/元数据填充等）与 interceptor（SQL 拦截器）
- redis：Redis 客户端与序列化策略等配置

```mermaid
graph TB
subgraph "基础设施模块"
CFG["config<br/>Spring 配置"]
PERS["persistence<br/>持久化基础"]
HANDLER["handler<br/>类型处理器/填充"]
INTER["interceptor<br/>SQL 拦截器"]
REDIS["redis<br/>缓存配置"]
end
CFG --> PERS
PERS --> HANDLER
PERS --> INTER
CFG --> REDIS
```

[本节为概念性结构说明，无需代码来源]

## 核心组件
- Spring 配置管理：通过 application.yml 与环境配置文件进行统一配置，结合 starter 自动装配完成 MyBatis-Plus、Redis、Flyway 等能力注入。
- MyBatis-Plus 持久化：提供分页、逻辑删除、自动填充、全局 SQL 拦截器等能力；可通过自定义 Interceptor 和 Handler 扩展。
- Redis 缓存：基于 spring-boot-starter-data-redis 的自动装配，提供 RedisTemplate 及序列化策略。
- 数据库迁移：使用 Flyway 管理版本化 SQL 脚本，确保数据库结构演进可追溯。
- 事务管理：基于 Spring 声明式事务，配合 MyBatis-Plus 的 Mapper 方法提供一致的事务边界。

**章节来源**
- [pom.xml:1-70](file://family-menu-infrastructure/pom.xml#L1-L70)
- [application.yml](file://family-menu-app/src/main/resources/application.yml)
- [application-dev.yml](file://family-menu-app/src/main/resources/application-dev.yml)
- [V1__init_database.sql](file://family-menu-app/src/main/resources/db/migration/V1__init_database.sql)

## 架构总览
下图展示了基础设施模块在整体应用中的位置与关键交互：Web 层调用业务层，业务层通过基础设施提供的持久化与缓存能力访问数据库与缓存；Flyway 在启动时执行数据库迁移；Spring 事务管理器保障数据一致性。

```mermaid
graph TB
WEB["Web 层"]
BUS["业务层"]
INFRA["基础设施模块"]
DB[("MySQL")]
REDIS[("Redis")]
FLYWAY["Flyway 迁移"]
WEB --> BUS
BUS --> INFRA
INFRA --> DB
INFRA --> REDIS
FLYWAY --> DB
```

[本节为概念性架构图，无需代码来源]

## 详细组件分析

### Spring 配置管理
- 配置入口：application.yml 作为主配置，环境差异化配置通过 application-{profile}.yml 覆盖。
- 自动装配：starter 引入后，Spring Boot 自动装配 JDBC、MyBatis-Plus、Redis、Flyway 等组件。
- 扩展点：可在 config 包下新增 @Configuration 类，对 Bean 生命周期、属性绑定、条件装配进行定制。

```mermaid
flowchart TD
Start(["应用启动"]) --> LoadYaml["加载 application.yml"]
LoadYaml --> Profile{"是否指定 profile?"}
Profile --> |是| LoadProfile["加载 application-{profile}.yml"]
Profile --> |否| AutoConfig["自动装配 Starter"]
LoadProfile --> AutoConfig
AutoConfig --> Ready(["上下文就绪"])
```

**章节来源**
- [application.yml](file://family-menu-app/src/main/resources/application.yml)
- [application-dev.yml](file://family-menu-app/src/main/resources/application-dev.yml)

### MyBatis-Plus 持久化配置
- 依赖：mybatis-plus-spring-boot3-starter 提供自动装配与通用能力。
- 常用能力：分页插件、逻辑删除、自动填充、全局 SQL 拦截器。
- 扩展点：
  - persistence/handler：实现 MetaObjectHandler 用于自动填充字段（如创建时间、更新时间）。
  - persistence/interceptor：实现 InnerInterceptor 或重写默认拦截器以增强 SQL 行为（如多租户、审计）。

```mermaid
classDiagram
class MyBatisPlusAutoConfig {
+configurePlugins()
+configureGlobalConfig()
}
class MetaObjectHandler {
+insertFill(metaObject)
+updateFill(metaObject)
}
class SqlInterceptor {
+intercept(executor, ms, parameter, rowBounds, resultHandler, boundSql)
}
MyBatisPlusAutoConfig --> MetaObjectHandler : "注册"
MyBatisPlusAutoConfig --> SqlInterceptor : "注册"
```

**章节来源**
- [pom.xml:36-40](file://family-menu-infrastructure/pom.xml#L36-L40)

### Redis 缓存配置
- 依赖：spring-boot-starter-data-redis 提供 RedisTemplate 与连接工厂自动装配。
- 关键点：
  - 序列化策略：建议使用 JSON 序列化以提升可读性与跨语言兼容性。
  - 连接参数：host、port、password、database、timeout 等通过配置中心统一管理。
  - 缓存注解：可使用 @Cacheable/@CacheEvict 等简化缓存操作。

```mermaid
sequenceDiagram
participant App as "应用"
participant RedisCfg as "Redis 配置"
participant RT as "RedisTemplate"
participant RDS as "Redis 服务"
App->>RedisCfg : 读取连接与序列化配置
RedisCfg-->>App : 提供 RedisTemplate Bean
App->>RT : set(key, value)
RT->>RDS : SET key value
RDS-->>RT : OK
RT-->>App : 返回结果
```

**章节来源**
- [pom.xml:49-53](file://family-menu-infrastructure/pom.xml#L49-L53)

### 拦截器实现与数据访问层基础设施
- 拦截器用途：
  - 审计：记录 SQL 执行耗时、入参出参（脱敏）。
  - 权限：动态改写 SQL 增加租户/用户维度过滤。
  - 调试：打印完整 SQL 与执行计划（仅开发环境）。
- 数据访问层：
  - 通过 MyBatis-Plus 的 BaseMapper 与 Service 层封装 CRUD。
  - 结合 Flyway 管理 DDL/DML 变更，保证环境一致性。

```mermaid
flowchart TD
A["业务调用"] --> B["Service 层"]
B --> C["MyBatis-Plus Mapper"]
C --> D["SQL 拦截器"]
D --> E["JDBC 驱动"]
E --> F["MySQL"]
D --> G["日志/监控"]
```

**章节来源**
- [pom.xml:30-47](file://family-menu-infrastructure/pom.xml#L30-L47)

### 数据库连接池与事务管理
- 连接池：Spring Boot 默认使用 HikariCP，可通过 spring.datasource.* 调整连接数、超时、空闲回收等。
- 事务：
  - 声明式事务：@Transactional 控制方法级事务边界。
  - 传播行为：REQUIRED、REQUIRES_NEW 等根据场景选择。
  - 回滚规则：指定 rollbackFor 捕获非 RuntimeException。

```mermaid
sequenceDiagram
participant Svc as "Service"
participant Tx as "事务管理器"
participant MP as "MyBatis-Plus"
participant DS as "数据源(Hikari)"
participant DB as "MySQL"
Svc->>Tx : 开启事务
Tx->>MP : 执行 SQL
MP->>DS : 获取连接
DS->>DB : 提交/回滚
Tx-->>Svc : 事务提交/回滚
```

**章节来源**
- [pom.xml:30-34](file://family-menu-infrastructure/pom.xml#L30-L34)

### 日志记录与监控指标
- 日志：
  - SQL 日志：通过 MyBatis-Plus 的 LogFactory 或日志框架输出。
  - 业务日志：按模块划分日志级别与输出目标。
- 监控：
  - 连接池指标：HikariPool 暴露活跃连接、等待队列等。
  - Redis 指标：命令耗时、命中率等。
  - 外部系统：Prometheus/Grafana 采集 JVM、容器与中间件指标。

[本节为通用指导，无需代码来源]

### 数据库迁移（Flyway）
- 脚本管理：db/migration 下的 V{version}__description.sql 顺序执行。
- 校验：Flyway 校验脚本哈希，防止历史脚本被篡改。
- 环境隔离：不同环境可配置不同的 baseline 与 target 版本。

```mermaid
flowchart TD
Start(["应用启动"]) --> CheckFlyway["检查 Flyway 状态"]
CheckFlyway --> HasMigrations{"是否存在未执行迁移?"}
HasMigrations --> |是| RunMigrate["执行迁移脚本"]
HasMigrations --> |否| Ready(["继续启动"])
RunMigrate --> Ready
```

**章节来源**
- [pom.xml:55-65](file://family-menu-infrastructure/pom.xml#L55-L65)
- [V1__init_database.sql](file://family-menu-app/src/main/resources/db/migration/V1__init_database.sql)

## 依赖关系分析
infrastructure 模块对外暴露持久化与缓存能力，依赖如下：
- family-menu-common：公共模型、常量、异常等。
- Spring JDBC：数据源与事务基础。
- MyBatis-Plus：ORM 与增强能力。
- MySQL 驱动：数据库访问。
- Redis：缓存与分布式会话等。
- Flyway：数据库版本管理。

```mermaid
graph LR
COMMON["family-menu-common"]
Jdbc["spring-boot-starter-jdbc"]
MP["mybatis-plus-spring-boot3-starter"]
MySQL["mysql-connector-j"]
RedisStarter["spring-boot-starter-data-redis"]
Flyway["flyway-core / flyway-mysql"]
INFRA["family-menu-infrastructure"] --> COMMON
INFRA --> Jdbc
INFRA --> MP
INFRA --> MySQL
INFRA --> RedisStarter
INFRA --> Flyway
```

**图表来源**
- [pom.xml:21-67](file://family-menu-infrastructure/pom.xml#L21-L67)

**章节来源**
- [pom.xml:21-67](file://family-menu-infrastructure/pom.xml#L21-L67)

## 性能考虑
- 连接池调优：合理设置最大连接数、最小空闲连接、连接超时与获取超时，避免连接泄漏与饥饿。
- SQL 优化：利用 MyBatis-Plus 分页插件与索引设计，减少全表扫描。
- 缓存策略：热点数据优先走 Redis，注意缓存穿透、击穿、雪崩防护；设置合理的过期时间与更新策略。
- 事务粒度：尽量缩小事务范围，避免长事务导致连接占用过久。
- 监控告警：接入连接池与 Redis 指标，建立阈值告警。

[本节为通用指导，无需代码来源]

## 故障排查指南
- 无法连接数据库：
  - 检查 application.yml 中数据源 URL、用户名、密码是否正确。
  - 确认 Flyway 迁移是否成功执行。
- Redis 连接失败：
  - 核对 host、port、password、database 配置。
  - 检查网络连通性与防火墙策略。
- SQL 执行缓慢：
  - 查看慢查询日志与执行计划，补充必要索引。
  - 检查是否缺少分页或存在 N+1 查询问题。
- 事务不生效：
  - 确认方法被 @Transactional 标注且未被同类内部调用绕过。
  - 检查异常类型是否在 rollbackFor 范围内。

[本节为通用指导，无需代码来源]

## 结论
infrastructure 模块通过 Spring 自动装配与 MyBatis-Plus、Redis、Flyway 的组合，提供了稳定可扩展的数据访问与缓存基础设施。通过合理的配置与拦截器扩展，可满足审计、权限、性能监控等多维需求。建议在团队内统一配置规范与最佳实践，确保各环境一致性与可维护性。

[本节为总结性内容，无需代码来源]

## 附录
- 配置示例路径：
  - 主配置：[application.yml](file://family-menu-app/src/main/resources/application.yml)
  - 开发环境：[application-dev.yml](file://family-menu-app/src/main/resources/application-dev.yml)
- 初始化脚本：
  - 初始建库：[V1__init_database.sql](file://family-menu-app/src/main/resources/db/migration/V1__init_database.sql)

**章节来源**
- [application.yml](file://family-menu-app/src/main/resources/application.yml)
- [application-dev.yml](file://family-menu-app/src/main/resources/application-dev.yml)
- [V1__init_database.sql](file://family-menu-app/src/main/resources/db/migration/V1__init_database.sql)