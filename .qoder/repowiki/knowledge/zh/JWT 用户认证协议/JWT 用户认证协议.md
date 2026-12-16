---
kind: external_dependency
name: JWT 用户认证协议
slug: jwt-jjwt
category: external_dependency
category_hints:
    - auth_protocol
scope:
    - '**'
---

### JWT
- 用途：后续用于用户认证（当前阶段暂不实现完整登录流程，但依赖已预留）。
- 集成点：`family-menu-web` 模块的鉴权拦截器/过滤器；密钥等敏感信息不得硬编码进代码，应通过环境变量注入。
- 注意：本仓库只声明了 jjwt 三件套，未引入 Spring Security，认证实现需自行基于拦截器完成。