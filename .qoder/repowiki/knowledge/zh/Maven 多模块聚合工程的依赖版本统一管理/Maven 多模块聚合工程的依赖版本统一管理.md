---
kind: dependency_management
name: Maven 多模块聚合工程的依赖版本统一管理
category: dependency_management
scope:
    - '**'
source_files:
    - pom.xml
    - family-menu-app/pom.xml
    - family-menu-web/pom.xml
    - family-menu-infrastructure/pom.xml
    - family-menu-business/pom.xml
    - family-menu-system/pom.xml
    - family-menu-common/pom.xml
---

## 1. 使用的系统/方案

本项目采用 **Maven 多模块聚合工程**（`pom` packaging）管理依赖，通过父 POM 的 `<dependencyManagement>` + `<properties>` 集中声明第三方库版本，子模块仅声明 `groupId`/`artifactId`，不写版本号。

- 构建工具：Maven（`.mvn/` 目录存在，但为空，未使用 `.mvn/maven.config` 或 wrapper）。
- 包管理器：Maven Central（默认仓库），未发现私有仓库、`settings.xml` 覆盖或 `vendor/` 策略。
- 无 lockfile：仓库中不存在 `maven-dependency-tree` 快照或锁定文件；依赖解析由 Maven 本地仓库缓存决定。

## 2. 关键文件

- `/pom.xml` —— 聚合父 POM，声明 `<modules>`、`<properties>`、`<dependencyManagement>`、`<build><plugins>`。
- `/family-menu-app/pom.xml` —— 应用启动模块，引入 `spring-boot-maven-plugin` 执行 `repackage`，生成可执行 Jar。
- `/family-menu-web/pom.xml` —— Web API 层，引入 `springdoc-openapi-starter-webmvc-ui`、`spring-boot-starter-web`、`spring-boot-starter-validation`。
- `/family-menu-infrastructure/pom.xml` —— 基础设施层，引入 MyBatis-Plus、MySQL 驱动、Redis、Flyway。
- `/family-menu-business/pom.xml`、`/family-menu-system/pom.xml` —— 业务与系统模块，仅依赖 `common` 与 `infrastructure`。
- `/family-menu-common/pom.xml` —— 纯公共模块，无依赖声明。

## 3. 架构与约定

### 3.1 版本集中管理

父 POM 在 `<properties>` 中定义以下版本变量：

| 属性 | 值 |
|---|---|
| `java.version` / `maven.compiler.release` | `21` |
| `spring-boot.version` | `3.5.8` |
| `mybatis-plus.version` | `3.5.15` |
| `springdoc.version` | `2.8.14` |
| `jjwt.version` | `0.12.6` |

在 `<dependencyManagement>` 中通过 `<scope>import</scope>` 引入 Spring Boot BOM：

```xml
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-dependencies</artifactId>
    <version>${spring-boot.version}</version>
    <type>pom</type>
    <scope>import</scope>
</dependency>
```

由此所有 `org.springframework.boot:*` 依赖（如 `spring-boot-starter-*`、`mysql-connector-j`、`spring-boot-starter-data-redis`、`flyway-core`、`flyway-mysql`）均继承 Spring Boot BOM 的版本，子模块无需指定 version。

除 Spring Boot BOM 之外的三方库在 `<dependencyManagement>` 中显式声明版本：

- `com.baomidou:mybatis-plus-spring-boot3-starter:${mybatis-plus.version}`
- `org.springdoc:springdoc-openapi-starter-webmvc-ui:${springdoc.version}`
- `io.jsonwebtoken:jjwt-api / jjwt-impl / jjwt-jackson:${jjwt.version}`

### 3.2 子模块依赖声明约定

- 所有子模块 `<parent>` 指向根 POM，`<version>` 统一为 `${project.version}`（即 `1.0.0-SNAPSHOT`）。
- 模块间依赖一律使用 `${project.version}`，不硬编码版本号。
- 模块依赖方向遵循分层：`app → web → (business, system) → infrastructure → common`。
- 运行时依赖（如 `mysql-connector-j`、`flyway-mysql`）显式标注 `<scope>runtime</scope>`。
- 插件版本集中在父 POM：`maven-compiler-plugin 3.14.1`，`spring-boot-maven-plugin` 通过 `${spring-boot.version}` 引用。

### 3.3 打包产物

`family-menu-app` 模块配置 `spring-boot-maven-plugin` 的 `repackage` goal，将依赖打入最终可执行 Jar。

## 4. 约定与约束

- **版本来源单一**：Spring Boot 生态依赖版本由 `spring-boot-dependencies` BOM 统一管控，升级框架只需改 `spring-boot.version` 一处。
- **非 BOM 依赖必须显式声明版本**：MyBatis-Plus、SpringDoc、JJWT 等不在 Spring Boot BOM 中的库需在父 POM 的 `<dependencyManagement>` 中声明，子模块引用时不写 version。
- **模块间版本同步**：所有内部模块依赖使用 `${project.version}`，保证同一构建上下文内版本一致。
- **Java 版本固定**：`java.version=21` 且 `maven.compiler.release=21`，编译目标锁定 Java 21。
- **无私有仓库/代理配置**：未发现 `.mvn/settings.xml`、`~/.m2/settings.xml` 或 `<repositories>` 自定义仓库配置，依赖全部从 Maven Central 拉取。
- **无依赖锁定机制**：仓库未提交 `*.lock` 类文件，也不存在 `versions-maven-plugin` 或 `depcheck` 等自动升级/校验插件，依赖更新需人工修改父 POM 属性。
- **无 vendoring**：项目未使用 `maven-shade-plugin` 进行依赖重定位，也未将第三方 jar 随源码提交到 `vendor/` 目录。