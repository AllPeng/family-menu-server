# 公共模块 (family-menu-common)

<cite>
**本文引用的文件**   
- [pom.xml](file://family-menu-common/pom.xml)
- [FamilyMenuApplication.java](file://family-menu-app/src/main/java/com/familymenu/app/FamilyMenuApplication.java)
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
本仓库的 family-menu-common 模块定位为 Family Menu Server 的基础依赖层，旨在为上层业务与 Web 层提供统一的 API 规范、常量配置、枚举类型、异常处理机制、通用模型定义以及工具类实现。该模块通过标准化响应格式、错误码体系、分页参数与查询条件等通用组件，降低各子模块重复实现成本，提升一致性与可维护性。

当前代码库中，common 模块的 Java 源文件目录已预留（api/constant/enums/exception/model/util），但尚未包含具体实现文件。因此，本文在“详细组件分析”章节以设计蓝图的形式给出推荐的结构与用法示例路径，便于后续快速落地。

## 项目结构
common 模块采用按职责分层的包结构：
- api：统一 API 契约（如响应体、分页请求、查询条件）
- constant：全局常量（如默认页大小、时间格式、缓存键前缀）
- enums：领域与系统级枚举（如状态码、排序方向、数据可见性）
- exception：统一异常体系（业务异常、参数校验异常、全局异常处理器）
- model：通用数据模型（如分页结果、基础实体字段）
- util：通用工具方法（如分页构建、参数校验、序列化辅助）

```mermaid
graph TB
subgraph "common 模块"
A["api<br/>API 契约"]
B["constant<br/>常量配置"]
C["enums<br/>枚举类型"]
D["exception<br/>异常处理"]
E["model<br/>通用模型"]
F["util<br/>工具类"]
end
G["business 业务模块"]
H["web 接口模块"]
I["infrastructure 基础设施"]
J["system 系统模块"]
G --> A
G --> B
G --> C
G --> D
G --> E
G --> F
H --> A
H --> B
H --> C
H --> D
H --> E
H --> F
I --> B
I --> C
I --> E
J --> B
J --> C
J --> E
```

[此图为概念性结构示意，不直接映射到具体源码文件]

## 核心组件
- 统一响应格式：用于所有对外接口的返回结构，包含状态码、消息、数据与分页信息。
- 错误码定义：集中管理业务与系统错误码，便于前端展示与日志追踪。
- 分页参数与查询条件：统一分页入参与查询构造，避免重复逻辑。
- 通用模型：如基础实体字段（创建时间、更新时间、逻辑删除标记）、分页结果封装。
- 工具类：分页构建、参数校验、序列化辅助等。

由于 common 模块当前未包含具体实现，以下内容为设计建议与使用指引，实际实现后请替换为对应文件路径。

**本节无直接源码引用**

## 架构总览
common 模块作为横切关注点的基础设施，被 web、business、infrastructure、system 等模块共同依赖。其核心价值在于：
- 统一对外契约：确保 API 风格一致，便于前端对接与联调。
- 统一错误语义：通过异常与错误码，使错误处理可预期、可观测。
- 统一数据形态：通过通用模型与分页约定，减少样板代码。

```mermaid
graph TB
subgraph "common 模块"
R["ApiResponse<T><br/>统一响应"]
P["PageRequest/PageResult<br/>分页"]
Q["QueryCondition<br/>查询条件"]
EC["ErrorCode<br/>错误码"]
EX["BaseException<br/>基础异常"]
UT["Utils<br/>工具集"]
end
W["web 控制器层"]
B["business 业务层"]
S["system 系统层"]
I["infrastructure 基础设施"]
W --> R
W --> P
W --> Q
W --> EC
W --> EX
B --> R
B --> P
B --> Q
B --> EC
B --> EX
S --> R
S --> P
S --> Q
S --> EC
S --> EX
I --> R
I --> P
I --> Q
I --> EC
I --> EX
```

[此图为概念性依赖示意，不直接映射到具体源码文件]

## 详细组件分析

### API 规范与统一响应
- 目标：所有接口返回统一结构，包含状态码、消息、数据与可选的分页信息。
- 设计要点：
  - 成功态：code=0，message 为空或提示语，data 承载业务数据。
  - 失败态：code 非 0，message 携带可读错误信息，data 可为空。
  - 分页：当 data 为列表时，附带 total、pageNo、pageSize 等分页元信息。
- 使用方式：
  - 控制器与服务层统一返回 ApiResponse<T>。
  - 结合全局异常处理器将异常转换为统一响应。

```mermaid
classDiagram
class ApiResponse~T~ {
+int code
+String message
+T data
+static ok(data)
+static fail(code, message)
}
class PageResult~T~ {
+T[] items
+long total
+int pageNo
+int pageSize
}
class QueryCondition {
+String keyword
+Map~String,Object~ filters
+Sort sort
}
ApiResponse --> PageResult : "可选包含"
```

[此图为概念性类图，不直接映射到具体源码文件]

**本节无直接源码引用**

### 常量配置管理
- 目标：集中管理跨模块使用的常量，如默认页大小、时间格式、缓存键前缀、开关标志等。
- 设计要点：
  - 使用常量类或枚举进行分组管理。
  - 对易变值提供配置项占位，便于环境差异化。
- 使用方式：
  - 在 service、controller、infrastructure 中引用常量，避免魔法值。

```mermaid
flowchart TD
Start(["读取配置"]) --> Check{"是否来自配置文件?"}
Check --> |是| UseConfig["使用配置值"]
Check --> |否| UseDefault["使用默认常量"]
UseConfig --> End(["返回常量"])
UseDefault --> End
```

[此图为概念性流程图，不直接映射到具体源码文件]

**本节无直接源码引用**

### 枚举类型设计
- 目标：用枚举表达有限集合的状态、方向、可见性等，增强可读性与安全性。
- 设计要点：
  - 每个枚举需包含描述、排序权重、显示文本等元数据。
  - 提供 fromCode/fromName 等解析方法，保证健壮性。
- 使用方式：
  - 在 DTO、VO、数据库映射中使用枚举，避免字符串硬编码。

```mermaid
classDiagram
class StatusEnum {
+int code
+String desc
+fromCode(code)
+toDisplay()
}
class SortDirection {
+ASC
+DESC
+fromValue(value)
}
StatusEnum <.. SortDirection : "配合使用"
```

[此图为概念性类图，不直接映射到具体源码文件]

**本节无直接源码引用**

### 异常处理机制
- 目标：统一异常分类与转换，确保错误信息一致且可观测。
- 设计要点：
  - BaseException 作为所有业务异常的基类，携带错误码与附加信息。
  - 全局异常处理器捕获异常并转换为 ApiResponse.fail。
  - 参数校验异常与业务异常区分处理。
- 使用方式：
  - 业务层抛出带错误码的异常；Web 层无需手动 try-catch。

```mermaid
sequenceDiagram
participant Client as "客户端"
participant Controller as "控制器"
participant Service as "服务层"
participant GlobalHandler as "全局异常处理器"
participant Resp as "ApiResponse"
Client->>Controller : "发起请求"
Controller->>Service : "执行业务"
Service-->>Controller : "抛出业务异常"
Controller->>GlobalHandler : "触发异常拦截"
GlobalHandler->>Resp : "封装为 ApiResponse.fail"
Resp-->>Client : "统一错误响应"
```

[此图为概念性时序图，不直接映射到具体源码文件]

**本节无直接源码引用**

### 通用模型定义
- 目标：抽象出跨模块复用的数据模型，如基础字段、分页结果、查询条件。
- 设计要点：
  - 基础实体字段：id、createTime、updateTime、isDeleted 等。
  - 分页结果：items、total、pageNo、pageSize。
  - 查询条件：关键字、过滤条件、排序规则。
- 使用方式：
  - 业务 VO/DTO 继承基础字段，复用分页与查询能力。

```mermaid
erDiagram
BASE_ENTITY {
uuid id PK
datetime created_at
datetime updated_at
boolean is_deleted
}
PAGE_RESULT {
list items
long total
int page_no
int page_size
}
QUERY_CONDITION {
string keyword
map filters
sort sort
}
BASE_ENTITY ||--o{ PAGE_RESULT : "被分页封装"
QUERY_CONDITION ..> BASE_ENTITY : "用于筛选"
```

[此图为概念性 ER 图，不直接映射到具体源码文件]

**本节无直接源码引用**

### 工具类实现
- 目标：抽取通用逻辑为工具方法，提高复用率与一致性。
- 常见能力：
  - 分页构建：根据 PageRequest 生成分页对象。
  - 参数校验：统一校验注解或工具方法。
  - 序列化辅助：时间格式化、空值处理等。
- 使用方式：
  - 在 service、mapper、controller 中按需调用。

```mermaid
flowchart TD
In(["输入参数"]) --> Validate["参数校验"]
Validate --> Valid{"是否有效?"}
Valid --> |否| Error["返回错误响应"]
Valid --> |是| Build["构建分页/查询对象"]
Build --> Exec["执行业务查询"]
Exec --> Wrap["封装分页结果"]
Wrap --> Out(["输出响应"])
Error --> Out
```

[此图为概念性流程图，不直接映射到具体源码文件]

**本节无直接源码引用**

## 依赖关系分析
- common 模块被其他模块依赖，自身不依赖业务模块，保持低耦合。
- 启动入口扫描 com.familymenu 包，确保 common 中的组件能被自动发现与装配。

```mermaid
graph LR
Common["family-menu-common"]
App["family-menu-app<br/>启动入口"]
Business["family-menu-business"]
Web["family-menu-web"]
Infra["family-menu-infrastructure"]
System["family-menu-system"]
App --> Common
Business --> Common
Web --> Common
Infra --> Common
System --> Common
```

**图表来源**
- [FamilyMenuApplication.java:13-17](file://family-menu-app/src/main/java/com/familymenu/app/FamilyMenuApplication.java#L13-L17)

**章节来源**
- [FamilyMenuApplication.java:13-17](file://family-menu-app/src/main/java/com/familymenu/app/FamilyMenuApplication.java#L13-L17)

## 性能考虑
- 分页查询：优先在服务层与持久层使用分页，避免全表加载。
- 常量与枚举：编译期确定，零运行时开销。
- 工具方法：避免在热路径中进行反射或复杂计算，必要时引入缓存。
- 异常处理：尽量在入口处统一处理，减少分支判断带来的额外开销。

[本节为通用指导，不涉及具体源码]

## 故障排查指南
- 统一响应异常：检查全局异常处理器是否正确注册，错误码是否与业务一致。
- 分页问题：确认 PageRequest 参数合法性，注意 pageNo/pageSize 边界与默认值。
- 枚举解析失败：确保 fromCode/fromName 有兜底逻辑，避免空指针。
- 常量缺失：核对常量类是否被正确导入，配置文件是否覆盖默认值。

[本节为通用指导，不涉及具体源码]

## 结论
family-menu-common 模块为 Family Menu Server 提供了标准化的基础能力，包括统一响应、错误码、分页与查询、通用模型与工具方法。尽管当前尚未包含具体实现，但其包结构与职责划分清晰，便于后续快速落地与扩展。建议在实现阶段遵循本文的设计蓝图，确保各模块间的一致性与可维护性。

[本节为总结性内容，不涉及具体源码]

## 附录
- 模块 POM：[pom.xml](file://family-menu-common/pom.xml)
- 应用启动入口：[FamilyMenuApplication.java](file://family-menu-app/src/main/java/com/familymenu/app/FamilyMenuApplication.java)

**章节来源**
- [pom.xml:1-21](file://family-menu-common/pom.xml#L1-L21)
- [FamilyMenuApplication.java:13-17](file://family-menu-app/src/main/java/com/familymenu/app/FamilyMenuApplication.java#L13-L17)