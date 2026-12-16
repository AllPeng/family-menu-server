# Redis缓存配置

<cite>
**本文引用的文件**
- [RedisConfig.java](file://family-menu-infrastructure/src/main/java/com/familymenu/infrastructure/config/RedisConfig.java)
- [application.yml](file://family-menu-app/src/main/resources/application.yml)
- [application-dev.yml](file://family-menu-app/src/main/resources/application-dev.yml)
- [application-prod.yml](file://family-menu-app/src/main/resources/application-prod.yml)
- [application-test.yml](file://family-menu-app/src/main/resources/application-test.yml)
- [InfrastructureSmokeTest.java](file://family-menu-app/src/test/java/com/familymenu/app/InfrastructureSmokeTest.java)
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
本文件围绕 Redis 缓存的配置与使用进行系统化说明，涵盖连接配置、序列化策略、缓存键生成规则、过期时间管理、缓存穿透防护、缓存雪崩预防、数据同步策略、分布式锁实现思路以及监控指标与优化建议。文档基于仓库中实际存在的 Redis 配置类与环境配置文件进行分析，并结合测试用例展示基本读写流程。

## 项目结构
本项目采用多模块结构，Redis 相关配置集中在基础设施层，环境参数通过 Spring Boot 的 profile 机制区分开发、测试与生产环境。

```mermaid
graph TB
subgraph "应用启动"
APP["Spring Boot 应用"]
end
subgraph "基础设施层"
RC["RedisConfig<br/>自定义 RedisTemplate 与序列化"]
end
subgraph "配置中心"
YML["application.yml<br/>通用配置"]
DEV["application-dev.yml<br/>开发环境 Redis"]
TEST["application-test.yml<br/>测试环境 Redis"]
PROD["application-prod.yml<br/>生产环境 Redis"]
end
subgraph "测试"
SMOKETEST["InfrastructureSmokeTest<br/>RedisTemplate 冒烟测试"]
end
APP --> RC
APP --> YML
APP --> DEV
APP --> TEST
APP --> PROD
SMOKETEST --> RC
```

**图表来源**
- [RedisConfig.java:1-56](file://family-menu-infrastructure/src/main/java/com/familymenu/infrastructure/config/RedisConfig.java#L1-L56)
- [application.yml:1-24](file://family-menu-app/src/main/resources/application.yml#L1-L24)
- [application-dev.yml:1-24](file://family-menu-app/src/main/resources/application-dev.yml#L1-L24)
- [application-test.yml:1-23](file://family-menu-app/src/main/resources/application-test.yml#L1-L23)
- [application-prod.yml:1-24](file://family-menu-app/src/main/resources/application-prod.yml#L1-L24)
- [InfrastructureSmokeTest.java:1-60](file://family-menu-app/src/test/java/com/familymenu/app/InfrastructureSmokeTest.java#L1-L60)

**章节来源**
- [application.yml:1-24](file://family-menu-app/src/main/resources/application.yml#L1-L24)
- [application-dev.yml:1-24](file://family-menu-app/src/main/resources/application-dev.yml#L1-L24)
- [application-test.yml:1-23](file://family-menu-app/src/main/resources/application-test.yml#L1-L23)
- [application-prod.yml:1-24](file://family-menu-app/src/main/resources/application-prod.yml#L1-L24)

## 核心组件
- Redis 连接与序列化：通过自定义 RedisTemplate 统一 Key/Value 与 Hash Key/Hash Value 的序列化策略，Key 使用字符串序列化，Value 使用 JSON 序列化并启用类型信息以支持复杂对象反序列化。
- 环境化连接参数：通过 application-{dev|test|prod}.yml 提供不同环境的 Redis 主机、端口、数据库索引、超时与密码等参数。
- 基础能力验证：冒烟测试对 RedisTemplate 的写入、读取与删除进行端到端验证，确保序列化与连接配置生效。

**章节来源**
- [RedisConfig.java:1-56](file://family-menu-infrastructure/src/main/java/com/familymenu/infrastructure/config/RedisConfig.java#L1-L56)
- [application-dev.yml:8-15](file://family-menu-app/src/main/resources/application-dev.yml#L8-L15)
- [application-test.yml:8-15](file://family-menu-app/src/main/resources/application-test.yml#L8-L15)
- [application-prod.yml:8-15](file://family-menu-app/src/main/resources/application-prod.yml#L8-L15)
- [InfrastructureSmokeTest.java:31-49](file://family-menu-app/src/test/java/com/familymenu/app/InfrastructureSmokeTest.java#L31-L49)

## 架构总览
下图展示了从应用启动到 Redis 读写的整体流程，包括配置加载、模板初始化与测试用例中的读写调用。

```mermaid
sequenceDiagram
participant App as "应用"
participant Cfg as "RedisConfig"
participant RT as "RedisTemplate"
participant R as "Redis 服务器"
App->>Cfg : 初始化 Bean
Cfg->>RT : 创建并配置 RedisTemplateKey/Value 序列化
App->>RT : opsForValue().set(key, value, ttl)
RT->>R : SET key value EX ttl
App->>RT : opsForValue().get(key)
RT->>R : GET key
R-->>RT : value
RT-->>App : 反序列化的对象
```

**图表来源**
- [RedisConfig.java:24-40](file://family-menu-infrastructure/src/main/java/com/familymenu/infrastructure/config/RedisConfig.java#L24-L40)
- [InfrastructureSmokeTest.java:40-49](file://family-menu-app/src/test/java/com/familymenu/app/InfrastructureSmokeTest.java#L40-L49)

## 详细组件分析

### Redis 连接与序列化配置
- 连接工厂由 Spring Boot 自动装配，根据 spring.data.redis.* 配置项建立连接。
- RedisTemplate 的 Key 与 HashKey 使用 String 序列化；Value 与 HashValue 使用 GenericJackson2JsonRedisSerializer，并通过专用 ObjectMapper 注册 JavaTimeModule、禁用时间戳写入、激活默认类型信息，从而正确序列化/反序列化包含 Java 8 时间类型的对象。

```mermaid
classDiagram
class RedisConfig {
+redisTemplate(RedisConnectionFactory) RedisTemplate~String,Object~
-createObjectMapper() ObjectMapper
}
class RedisTemplate {
+setConnectionFactory(...)
+setKeySerializer(...)
+setValueSerializer(...)
+setHashKeySerializer(...)
+setHashValueSerializer(...)
+afterPropertiesSet()
}
class GenericJackson2JsonRedisSerializer {
+serialize(obj) byte[]
+deserialize(bytes) Object
}
class ObjectMapper {
+registerModule(module)
+disable(feature)
+activateDefaultTyping(...)
}
RedisConfig --> RedisTemplate : "创建并配置"
RedisTemplate --> GenericJackson2JsonRedisSerializer : "Value/HashValue 序列化"
GenericJackson2JsonRedisSerializer --> ObjectMapper : "使用"
```

**图表来源**
- [RedisConfig.java:24-54](file://family-menu-infrastructure/src/main/java/com/familymenu/infrastructure/config/RedisConfig.java#L24-L54)

**章节来源**
- [RedisConfig.java:1-56](file://family-menu-infrastructure/src/main/java/com/familymenu/infrastructure/config/RedisConfig.java#L1-L56)

### 环境化连接参数
- 开发环境：本地 Redis，端口 6379，数据库 0，超时 3000ms，密码通过环境变量注入。
- 测试环境：独立数据库索引 1，便于隔离测试数据。
- 生产环境：主机、端口、用户名、密码均通过环境变量注入，提升安全性与可移植性。

```mermaid
flowchart TD
Start(["应用启动"]) --> LoadProfile["加载 active profile"]
LoadProfile --> Dev{"是否 dev?"}
Dev --> |是| UseDev["使用 application-dev.yml<br/>host=localhost, port=6379, db=0"]
Dev --> |否| Test{"是否 test?"}
Test --> |是| UseTest["使用 application-test.yml<br/>db=1"]
Test --> |否| Prod["使用 application-prod.yml<br/>变量注入 host/port/password"]
UseDev --> Connect["建立 Redis 连接"]
UseTest --> Connect
Prod --> Connect
Connect --> Ready(["就绪"])
```

**图表来源**
- [application.yml:4-14](file://family-menu-app/src/main/resources/application.yml#L4-L14)
- [application-dev.yml:8-15](file://family-menu-app/src/main/resources/application-dev.yml#L8-L15)
- [application-test.yml:8-15](file://family-menu-app/src/main/resources/application-test.yml#L8-L15)
- [application-prod.yml:8-15](file://family-menu-app/src/main/resources/application-prod.yml#L8-L15)

**章节来源**
- [application-dev.yml:8-15](file://family-menu-app/src/main/resources/application-dev.yml#L8-L15)
- [application-test.yml:8-15](file://family-menu-app/src/main/resources/application-test.yml#L8-L15)
- [application-prod.yml:8-15](file://family-menu-app/src/main/resources/application-prod.yml#L8-L15)

### 缓存注解使用与缓存策略设计
- 当前代码库未引入 Spring Cache 或自定义缓存注解封装，因此不直接提供 @Cacheable/@CacheEvict 等注解的使用示例。
- 建议在业务层基于 RedisTemplate 构建统一的缓存访问抽象，例如：
  - 定义缓存命名空间与键前缀常量，避免键冲突。
  - 封装 get/set/delete 方法，集中处理序列化、异常与日志。
  - 结合业务语义设置合理的过期时间与降级策略。

[本节为概念性说明，不涉及具体源码文件]

### 缓存键生成规则
- 键应包含“业务域 + 实体标识 + 维度”三部分，例如：菜单:menu:{menuId}:latest。
- 对于集合型数据，建议使用 Hash 结构存储字段，HashKey 使用 String 序列化，HashValue 使用 JSON 序列化，已在 RedisTemplate 中统一配置。
- 键长度与复杂度需控制，避免过长导致网络开销增大。

[本节为概念性说明，不涉及具体源码文件]

### 过期时间管理
- 在写入时显式设置 TTL，避免脏数据长期驻留。
- 针对热点数据可采用较短 TTL 配合主动刷新；非热点数据可使用较长 TTL 降低后端压力。
- 建议在缓存服务层集中管理 TTL 策略，便于统一调整。

[本节为概念性说明，不涉及具体源码文件]

### 缓存穿透防护
- 对空结果也进行缓存（短 TTL），防止恶意或异常查询反复打到后端。
- 在缓存层增加请求去重与限流，避免瞬时高并发击穿。
- 对非法或越界参数进行前置校验，减少无效查询。

[本节为概念性说明，不涉及具体源码文件]

### 缓存雪崩预防
- 为不同键设置随机抖动 TTL，避免同一时刻大量键同时过期。
- 对关键热点数据采用多级缓存或本地缓存作为缓冲。
- 对 Redis 集群进行容量规划与弹性扩容，保障高可用。

[本节为概念性说明，不涉及具体源码文件]

### 缓存数据同步策略
- 写后更新：在数据变更后立即更新或删除对应缓存键，保证一致性。
- 延迟双删：先删缓存，再更新数据库，随后再次删除缓存，降低不一致窗口。
- 订阅变更：通过消息队列订阅数据变更事件，异步清理或更新缓存。

[本节为概念性说明，不涉及具体源码文件]

### 分布式锁实现
- 基于 Redis 的 SETNX/EXPIRE 或 Lua 脚本实现互斥锁，确保同一时刻只有一个实例执行关键逻辑。
- 锁需具备超时释放与重试退避机制，避免死锁与雪崩。
- 将锁粒度控制在最小范围，减少竞争与阻塞。

[本节为概念性说明，不涉及具体源码文件]

### 缓存监控指标
- 连接池指标：活跃连接数、等待线程数、连接失败次数。
- 命中率：GET 命中/总 GET 请求比例。
- 延迟：P95/P99 读写延迟。
- 内存与键数量：内存使用率、键总数、大键分布。
- 错误与超时：连接超时、序列化异常、命令失败统计。

[本节为概念性说明，不涉及具体源码文件]

### 缓存性能优化建议
- 合理选择数据结构：简单值用 String，关联字段用 Hash，列表用 List/Set/ZSet。
- 批量操作：使用 pipeline 或 mget/mset 减少往返次数。
- 压缩与序列化：对大对象进行压缩，必要时使用更高效的序列化方案。
- 热点保护：热点键单独维护，避免单键过大影响整体性能。

[本节为概念性说明，不涉及具体源码文件]

## 依赖关系分析
- RedisConfig 依赖 Spring Data Redis 的 RedisTemplate 与 Jackson 序列化器。
- 环境配置通过 Spring Boot 的 profile 机制注入，驱动 RedisConnectionFactory 的连接参数。
- 冒烟测试依赖 RedisTemplate 完成端到端读写验证。

```mermaid
graph LR
A["application*.yml"] --> B["RedisConnectionFactory"]
B --> C["RedisTemplate"]
C --> D["GenericJackson2JsonRedisSerializer"]
D --> E["ObjectMapper"]
F["InfrastructureSmokeTest"] --> C
```

**图表来源**
- [application-dev.yml:8-15](file://family-menu-app/src/main/resources/application-dev.yml#L8-L15)
- [application-test.yml:8-15](file://family-menu-app/src/main/resources/application-test.yml#L8-L15)
- [application-prod.yml:8-15](file://family-menu-app/src/main/resources/application-prod.yml#L8-L15)
- [RedisConfig.java:24-54](file://family-menu-infrastructure/src/main/java/com/familymenu/infrastructure/config/RedisConfig.java#L24-L54)
- [InfrastructureSmokeTest.java:31-49](file://family-menu-app/src/test/java/com/familymenu/app/InfrastructureSmokeTest.java#L31-L49)

**章节来源**
- [RedisConfig.java:1-56](file://family-menu-infrastructure/src/main/java/com/familymenu/infrastructure/config/RedisConfig.java#L1-L56)
- [InfrastructureSmokeTest.java:1-60](file://family-menu-app/src/test/java/com/familymenu/app/InfrastructureSmokeTest.java#L1-L60)

## 性能考虑
- 序列化开销：JSON 序列化适合可读性与兼容性，但需注意对象大小与嵌套层级，必要时启用压缩。
- 连接与超时：统一设置合理的超时时间，避免长尾请求拖慢整体吞吐。
- 键设计：避免大键与过多小键，合理划分命名空间与哈希结构。
- 批量与流水线：尽量合并命令，减少网络往返。
- 监控与告警：接入命中率、延迟与错误率的监控，及时发现问题。

[本节为通用指导，不涉及具体源码文件]

## 故障排查指南
- 连接失败：检查环境变量是否正确注入，确认 host/port/password/database 与网络连通性。
- 序列化异常：确认对象类型与 ObjectMapper 的类型信息配置一致，避免反序列化失败。
- 键冲突：核对命名空间与键前缀，确保业务域隔离。
- 性能问题：查看命中率与延迟，定位热点键与大键，优化 TTL 与数据结构。
- 测试验证：使用冒烟测试快速验证 RedisTemplate 的基本读写能力。

**章节来源**
- [application-dev.yml:8-15](file://family-menu-app/src/main/resources/application-dev.yml#L8-L15)
- [application-prod.yml:8-15](file://family-menu-app/src/main/resources/application-prod.yml#L8-L15)
- [RedisConfig.java:24-54](file://family-menu-infrastructure/src/main/java/com/familymenu/infrastructure/config/RedisConfig.java#L24-L54)
- [InfrastructureSmokeTest.java:40-49](file://family-menu-app/src/test/java/com/familymenu/app/InfrastructureSmokeTest.java#L40-L49)

## 结论
本项目通过自定义 RedisTemplate 实现了统一的 Key/Value 与 Hash 序列化策略，并使用 Spring Boot 的 profile 机制在不同环境中灵活配置 Redis 连接参数。当前未引入缓存注解封装，建议在业务层构建统一的缓存访问抽象，完善键生成、TTL 管理、穿透与雪崩防护、数据同步与分布式锁等策略，并接入监控与告警以提升稳定性与可观测性。

[本节为总结性内容，不涉及具体源码文件]

## 附录
- 常用配置项参考：
  - spring.data.redis.host/port/database/timeout/password
  - RedisTemplate 的 Key/Value/HashKey/HashValue 序列化器
- 测试要点：
  - 写入带 TTL 的值并读取验证
  - 删除键并确认不存在

[本节为补充信息，不涉及具体源码文件]