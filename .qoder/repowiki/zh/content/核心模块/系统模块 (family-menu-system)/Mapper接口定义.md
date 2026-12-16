# Mapper接口定义

<cite>
**本文档引用的文件**
- [application.yml](file://family-menu-app/src/main/resources/application.yml)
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
本章节面向Family Menu Server的Mapper接口定义，围绕MyBatis-Plus在该项目中的使用方式与最佳实践进行系统化说明。文档重点涵盖：
- MyBatis-Plus基础CRUD封装与扩展点
- @Mapper注解与BaseMapper继承关系
- QueryWrapper条件构造器的使用
- 动态SQL、分页查询、批量操作优化与多表关联查询
- SQL映射文件组织与配置要点
- 结合本项目数据库结构的示例化建议与优化技巧

## 项目结构
本项目采用分层模块化设计，数据访问层（Mapper）位于业务模块中，配合MyBatis-Plus完成持久化操作。关键配置集中在应用启动模块的资源文件中，包括MyBatis-Plus扫描路径、驼峰命名映射以及全局主键策略等。

```mermaid
graph TB
subgraph "应用层"
APP["应用入口<br/>FamilyMenuApplication"]
CFG["应用配置<br/>application.yml"]
end
subgraph "基础设施层"
MP["MyBatis-Plus<br/>BaseMapper/QueryWrapper/分页插件"]
DB[("MySQL 8.4")]
end
subgraph "系统/业务层"
MAPPER["Mapper接口<br/>@Mapper + BaseMapper<T>"]
SERVICE["Service服务层"]
ENTITY["实体类<br/>对应数据库表"]
end
APP --> CFG
CFG --> MP
MP --> MAPPER
MAPPER --> ENTITY
MAPPER --> DB
SERVICE --> MAPPER
```

图表来源
- [application.yml:11-18](file://family-menu-app/src/main/resources/application.yml#L11-L18)

章节来源
- [application.yml:1-24](file://family-menu-app/src/main/resources/application.yml#L1-L24)

## 核心组件
- MyBatis-Plus集成要点
  - mapper-locations：统一扫描XML映射文件
  - map-underscore-to-camel-case：开启下划线到驼峰的自动映射
  - global-config.db-config.id-type：默认主键生成策略为assign_id（雪花算法）
- Mapper接口规范
  - 使用@Mapper注解声明接口
  - 继承BaseMapper<T>获得基础CRUD能力
  - 自定义方法通过XML或注解SQL实现
- 条件构造器
  - QueryWrapper用于构建复杂查询条件
  - 支持链式API、逻辑运算、排序、分组等
- 分页与批量
  - 分页需启用分页插件并在Service层调用Page对象
  - 批量插入建议使用saveBatch/updateBatchById等方法

章节来源
- [application.yml:11-18](file://family-menu-app/src/main/resources/application.yml#L11-L18)

## 架构总览
下图展示从Web请求到数据访问的整体流程，突出Mapper在其中的位置以及与MyBatis-Plus的关系。

```mermaid
sequenceDiagram
participant Client as "客户端"
participant Controller as "控制器"
participant Service as "服务层"
participant Mapper as "Mapper接口"
participant MP as "MyBatis-Plus"
participant DB as "数据库"
Client->>Controller : "HTTP请求"
Controller->>Service : "调用业务方法"
Service->>Mapper : "执行CRUD/自定义查询"
Mapper->>MP : "委托给MyBatis-Plus"
MP->>DB : "执行SQL"
DB-->>MP : "返回结果集"
MP-->>Mapper : "封装为实体/DTO"
Mapper-->>Service : "返回数据"
Service-->>Controller : "业务结果"
Controller-->>Client : "响应数据"
```

图表来源
- [application.yml:11-18](file://family-menu-app/src/main/resources/application.yml#L11-L18)

## 详细组件分析

### Mapper接口设计规范
- 注解与继承
  - 使用@Mapper标注接口，便于Spring扫描装配
  - 继承BaseMapper<T>，获得insert、selectById、updateById、deleteById等基础方法
- 方法命名与返回值
  - 单条记录查询返回T或Result类型
  - 列表查询返回List<T>或Page<T>（分页）
  - 更新/删除返回int影响行数
- XML映射文件
  - 在mapper-locations指定的路径下放置XML
  - 复杂SQL、动态SQL、多表关联建议在XML中维护

```mermaid
classDiagram
class BaseMapper~T~ {
+insert(entity) int
+selectById(id) T
+updateById(entity) int
+deleteById(id) int
+selectList(wrapper) T[]
+selectPage(page, wrapper) Page~T~
}
class UserMapper {
+selectByNickname(nickname) User[]
+selectActiveUsers() User[]
}
BaseMapper <|-- UserMapper : "继承"
```

图表来源
- [application.yml:11-18](file://family-menu-app/src/main/resources/application.yml#L11-L18)

章节来源
- [application.yml:11-18](file://family-menu-app/src/main/resources/application.yml#L11-L18)

### 条件构造器QueryWrapper的使用
- 常见用法
  - 精确匹配：eq、ne
  - 模糊匹配：like、notLike
  - 范围查询：between、in、notIn
  - 排序与分页：orderByAsc/Desc、page
- 组合条件
  - and/or嵌套
  - lambda形式避免硬编码字段名
- 适用场景
  - 菜单筛选、菜谱搜索、任务状态过滤等

```mermaid
flowchart TD
Start(["开始"]) --> Build["构建QueryWrapper条件"]
Build --> AddEq["添加精确条件 eq/ne"]
AddEq --> AddLike["添加模糊条件 like/notLike"]
AddLike --> AddRange["添加范围条件 between/in"]
AddRange --> AddSort["添加排序 orderBy"]
AddSort --> Execute["执行查询 selectList/selectPage"]
Execute --> End(["结束"])
```

### 动态SQL与XML映射
- 动态SQL标签
  - if/choose/when/otherwise：条件分支
  - foreach：集合遍历（IN条件、批量插入）
  - trim/set：去除多余逗号或关键字
- 多表关联
  - 使用JOIN连接用户、家庭、菜单、菜品、菜谱等表
  - 合理选择LEFT JOIN/INNER JOIN，避免笛卡尔积
- 分页查询
  - 在Service层传入Page对象，Mapper返回Page<T>
  - 注意count查询的性能优化

```mermaid
flowchart TD
Entry(["进入Mapper方法"]) --> CheckParams{"参数是否包含可选条件?"}
CheckParams --> |是| BuildDynamic["拼接动态SQL片段"]
CheckParams --> |否| UseBase["使用基础查询"]
BuildDynamic --> JoinTables["按需JOIN关联表"]
JoinTables --> ApplyPagination{"是否需要分页?"}
ApplyPagination --> |是| WrapPage["包装Page对象"]
ApplyPagination --> |否| ReturnList["返回列表"]
WrapPage --> ReturnPage["返回Page<T>"]
UseBase --> ReturnList
ReturnList --> Exit(["退出"])
ReturnPage --> Exit
```

### 分页查询实现
- 启用分页插件（需在配置类中注册）
- Service层创建Page对象并传入Mapper
- Mapper方法签名返回Page<T>
- 注意事项
  - count查询尽量只查必要字段
  - 避免在分页SQL中使用过多子查询

章节来源
- [application.yml:11-18](file://family-menu-app/src/main/resources/application.yml#L11-L18)

### 批量操作优化
- 批量插入
  - 使用saveBatch减少往返次数
  - 大数量分批提交，控制事务大小
- 批量更新
  - updateBatchById按ID批量更新
  - 复杂批量更新可借助XML的foreach+CASE WHEN
- 性能建议
  - 关闭不必要的日志输出
  - 合理设置批大小（如500/1000）

章节来源
- [application.yml:11-18](file://family-menu-app/src/main/resources/application.yml#L11-L18)

### 多表关联查询
- 典型关联
  - 用户与家庭：sys_user ↔ biz_family_member
  - 菜单与明细：biz_menu ↔ biz_menu_item
  - 菜谱与食材/媒体：biz_recipe ↔ biz_recipe_ingredient/media
- 查询策略
  - 优先使用索引列作为JOIN条件
  - 对高频查询建立覆盖索引
  - 使用视图或物化视图简化复杂查询

章节来源
- [V1__init_database.sql:14-302](file://family-menu-app/src/main/resources/db/migration/V1__init_database.sql#L14-L302)

### 具体Mapper接口示例（基于现有表结构）
以下示例以“每日菜单”和“菜单明细”为例，给出接口设计与SQL思路（不直接展示代码内容，仅给出路径与要点）：
- 接口设计
  - 继承BaseMapper<BizMenu>
  - 提供按家庭ID与日期范围查询的方法
  - 提供分页查询已确认菜单的方法
- SQL要点
  - 使用LEFT JOIN biz_menu_item获取明细
  - 使用GROUP BY聚合统计菜品数量
  - 使用ORDER BY menu_date DESC排序

章节来源
- [V1__init_database.sql:196-234](file://family-menu-app/src/main/resources/db/migration/V1__init_database.sql#L196-L234)

## 依赖关系分析
- 模块依赖
  - application.yml负责MyBatis-Plus的基础配置
  - V1__init_database.sql定义数据库表结构与索引
- 运行时依赖
  - MyBatis-Plus在启动时扫描@Mapper接口
  - XML映射文件由mapper-locations指定路径加载

```mermaid
graph LR
A["application.yml"] --> B["MyBatis-Plus配置"]
B --> C["@Mapper接口扫描"]
C --> D["XML映射文件加载"]
E["V1__init_database.sql"] --> F["数据库表与索引"]
D --> F
```

图表来源
- [application.yml:11-18](file://family-menu-app/src/main/resources/application.yml#L11-L18)
- [V1__init_database.sql:14-302](file://family-menu-app/src/main/resources/db/migration/V1__init_database.sql#L14-L302)

章节来源
- [application.yml:11-18](file://family-menu-app/src/main/resources/application.yml#L11-L18)
- [V1__init_database.sql:14-302](file://family-menu-app/src/main/resources/db/migration/V1__init_database.sql#L14-L302)

## 性能考虑
- 索引优化
  - 为常用查询字段建立复合索引（如family_id+menu_date）
  - 避免在WHERE中对字段进行函数计算
- SQL优化
  - 减少SELECT *，只取必要字段
  - 合理使用EXPLAIN分析执行计划
- 分页优化
  - 深分页时使用延迟关联或游标分页
- 批量优化
  - 控制单次事务大小，避免长事务
  - 使用JDBC批处理或框架提供的批量方法

## 故障排查指南
- 常见问题
  - XML未扫描：检查mapper-locations是否正确
  - 驼峰映射异常：确认map-underscore-to-camel-case已开启
  - 主键冲突：确认id-type与实体主键策略一致
- 定位步骤
  - 查看日志级别与包路径
  - 打印生成的SQL语句
  - 使用数据库工具验证SQL执行计划

章节来源
- [application.yml:11-18](file://family-menu-app/src/main/resources/application.yml#L11-L18)

## 结论
通过合理的Mapper接口设计与MyBatis-Plus的配置，可以在Family Menu Server中高效地完成CRUD、动态SQL、分页与批量操作。结合数据库索引与SQL优化，能够显著提升查询性能与系统稳定性。

## 附录
- 参考表结构
  - 用户表、家庭表、家庭成员表、菜品表、菜谱表、菜谱步骤表、菜谱食材表、菜谱媒体表、菜谱收藏表、每日菜单表、菜单明细表、采购清单表、采购明细表、家庭任务表
- 配置要点回顾
  - mapper-locations、map-underscore-to-camel-case、global-config.db-config.id-type

章节来源
- [V1__init_database.sql:14-302](file://family-menu-app/src/main/resources/db/migration/V1__init_database.sql#L14-L302)
- [application.yml:11-18](file://family-menu-app/src/main/resources/application.yml#L11-L18)