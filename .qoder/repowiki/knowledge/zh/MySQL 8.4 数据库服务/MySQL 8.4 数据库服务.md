---
kind: external_dependency
name: MySQL 8.4 数据库服务
slug: mysql
category: external_dependency
category_hints:
    - vendor_identity
scope:
    - '**'
---

### MySQL
- 字符集：`utf8mb4`，排序规则 `utf8mb4_unicode_ci`；密码通过环境变量 `MYSQL_ROOT_PASSWORD` 注入。
- 应用侧连接地址为 `localhost:3307`，由 `application-dev.yml` 指定；测试/生产环境必须通过环境变量提供数据库地址、用户名、密码。
- 数据持久化在 Docker volume `mysql_data`，任务书明确要求不得删除该卷或重复执行初始化 SQL。
- Flyway 迁移文件位于 `family-menu-app/src/main/resources/db/migration/`，当前仅 `V1__init_schema.sql`，后续变更使用 `V2__add_xxx.sql` 形式追加。