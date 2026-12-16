---
kind: build_system
name: Maven 多模块聚合构建与 Docker Compose 编排
category: build_system
scope:
    - '**'
source_files:
    - pom.xml
    - family-menu-app/pom.xml
    - family-menu-common/pom.xml
    - docker-compose.yml
---

## 1. 构建系统概览

本项目采用 **Maven 聚合父工程**（`packaging=pom`）作为唯一构建入口，通过 `pom.xml` 的 `<modules>` 声明六个子模块，统一收敛 Java/Spring Boot/MyBatis-Plus/SpringDoc/JJWT 的版本号。可执行产物由 `family-menu-app` 模块借助 `spring-boot-maven-plugin` 的 `repackage` goal 生成 Spring Boot Fat Jar；容器编排使用仓库根目录的 `docker-compose.yml` 拉起 MySQL 8.4 与 Redis 7.4 Alpine。

## 2. 关键文件

- `pom.xml`：聚合父 POM，声明 `<modules>`、`<properties>` 版本集中管理、`<dependencyManagement>` 依赖版本锁定、`<build><plugins>` 统一 `maven-compiler-plugin`（release=21）。
- `family-menu-app/pom.xml`：唯一装配 `spring-boot-maven-plugin` 并绑定 `repackage` goal 的模块，产出可执行 jar。
- `family-menu-common/pom.xml` 等其余子模块 POM：仅继承父 POM，无额外插件配置，保持最小化。
- `docker-compose.yml`：定义 `mysql`（`mysql:8.4`，端口 `127.0.0.1:3307`，字符集 `utf8mb4_unicode_ci`）与 `redis`（`redis:7.4-alpine`，端口 `127.0.0.1:6379`，开启 AOF + 密码认证），均带 `healthcheck`。
- `.mvn/`：存在但为空目录，未启用 Maven Wrapper。

## 3. 架构与约定

### 3.1 模块分层与依赖方向
父 POM 中 `<modules>` 顺序为 `common → infrastructure → system → business → web → app`，体现自底向上的依赖链：
- `family-menu-common`：纯工具/枚举/常量/模型，无业务依赖。
- `family-menu-infrastructure`：基础设施（Redis、持久化拦截器等）。
- `family-menu-system`：系统实体、Mapper、Service。
- `family-menu-business`：领域业务（dish/family/menu/recipe/shopping/task/user）。
- `family-menu-web`：Controller、DTO、VO、Advice、Config。
- `family-menu-app`：启动类 `FamilyMenuApplication`，依赖 `family-menu-web`，打包为可执行 jar。

### 3.2 版本管理策略
所有第三方框架版本集中在父 POM 的 `<properties>` 中（`java.version=21`、`spring-boot.version=3.5.8`、`mybatis-plus.version=3.5.15`、`springdoc.version=2.8.14`、`jjwt.version=0.12.6`），并通过 `<dependencyManagement>` 以 `import` scope 引入 `spring-boot-dependencies` BOM，子模块引用时不写 `<version>`。

### 3.3 编译与打包
- 编译器：`maven-compiler-plugin` 3.14.1，`<release>21</release>`，与 `maven.compiler.release=21` 保持一致。
- 源码编码：`project.build.sourceEncoding=UTF-8`。
- 打包：仅 `family-menu-app` 模块启用 `spring-boot-maven-plugin`，goal 为 `repackage`，将普通 jar 重打包为可执行 fat jar。
- 测试：未发现 `maven-surefire-plugin` / `maven-failsafe-plugin` 自定义配置，使用 Maven 默认 Surefire 行为。

### 3.4 环境与部署
- 环境配置：`family-menu-app/src/main/resources` 下提供 `application.yml`、`application-dev.yml`、`application-test.yml`、`application-prod.yml` 四份 profile 配置。
- 数据库迁移：`family-menu-app/src/main/resources/db/migration/V1__init_database.sql`（Flyway 风格命名）。
- 本地依赖服务：`docker-compose.yml` 提供 MySQL 与 Redis，端口映射到 `127.0.0.1`，数据通过 named volume (`mysql_data`、`redis_data`) 持久化。

## 4. 约定与约束

- **模块清单固定**：新增子模块需在根 `pom.xml` 的 `<modules>` 中注册，否则不会被聚合构建识别（来源：根 `pom.xml` 第 17–24 行）。
- **版本号单一来源**：所有子模块不得在 `<dependencies>` 中重复声明已托管于父 POM 的框架版本，应直接引用 artifactId（来源：根 `pom.xml` 的 `<dependencyManagement>` 与 `family-menu-common/pom.xml` 的最小化写法）。
- **Java 版本锁定**：编译目标与源码 release 均为 21（`java.version`、`maven.compiler.release`、`maven-compiler-plugin.release` 三者一致）。
- **可执行产物位置**：只有 `family-menu-app` 模块会输出 Spring Boot 可执行 jar，其他模块仅产出普通 jar（来源：`family-menu-app/pom.xml` 中唯一的 `spring-boot-maven-plugin` 配置）。
- **依赖服务端口约定**：MySQL 暴露 `127.0.0.1:3307`，Redis 暴露 `127.0.0.1:6379`，应用需按此地址连接（来源：`docker-compose.yml` 第 12、34 行）。
- **健康检查要求**：MySQL 与 Redis 服务均定义了 `healthcheck`，compose 启动时会等待就绪（来源：`docker-compose.yml` 第 18–24、41–47 行）。
- **无 CI/流水线**：仓库中未发现 GitHub Actions、Jenkinsfile、`.github/workflows` 或 `build*.sh`/`Makefile`，构建与发布目前依赖本地 Maven + docker-compose（来源：根目录扫描结果）。
- **无 Dockerfile**：项目未提供镜像构建脚本，容器编排仅用于运行外部 MySQL/Redis 服务（来源：根目录扫描结果）。
