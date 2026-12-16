---
kind: external_dependency
name: MyBatis-Plus ORM 框架
slug: mybatis-plus
category: external_dependency
category_hints:
    - framework_behavior
scope:
    - '**'
---

### MyBatis-Plus
- 关键行为约定：
  - 分页插件需显式配置，并使用 MySQL 方言。
  - 实体 ID 生成策略为雪花算法 `ASSIGN_ID`。
  - 开启下划线转驼峰映射（`map-underscore-to-camel-case=true`）。
  - Mapper XML 扫描路径固定为 `classpath*:/mapper/**/*.xml`。
- 业务代码不应直接写 SQL，而应通过 MP 提供的分页和 CRUD 能力完成查询。