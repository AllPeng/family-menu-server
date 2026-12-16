---
kind: external_dependency
name: Redis 7.4 缓存服务
slug: redis
category: external_dependency
category_hints:
    - vendor_identity
scope:
    - '**'
---

### Redis
- 版本：7.4-alpine，容器名 `family-menu-redis`，端口 `6379`，启用 AOF（`--appendonly yes`）并以 `REDIS_PASSWORD` 作为 requirepass。
- 数据持久化在 Docker volume `redis_data`。
- 应用侧通过 `RedisTemplate` 访问，Key 使用 String 序列化、Value 使用 JSON 序列化，禁止使用不安全的默认 Java 原生序列化。
- 配置需保留 Spring Boot 自动配置能力，不要重复创建冲突的连接工厂。
- 本地开发连接 `localhost:6379`；测试/生产环境必须通过环境变量提供 Redis 地址和密码。