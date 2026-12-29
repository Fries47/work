# 设备维护工单管理系统

> 课程：工业互联网应用系统后端技术 · 开放性考试（课程设计）
> 技术栈：Vue 3 + Spring Boot 3 + MySQL + RBAC + JWT

---

## 一、项目简介

- **题目名称**：设备维护工单管理系统
- **解决的问题**：面向工业互联网车间场景，实现设备档案的统一管理与维修工单的线上流转。工人发现设备故障后在线提交报修，主管派单给维修人员，维修人员处理后标记完成，全过程留痕、状态可追溯，替代纸质/口头报修流程。
- **目标用户**：车间主管、维修工人、系统管理员。

---

## 二、信息表

| 姓名 | 学号 | 负责模块 | 主要文件/目录 |
|------|------|----------|---------------|
| （请填写姓名） | （请填写学号） | 全栈（后端为主 + 演示前端） | `backend/src/main/java/com/example/maintenance/`、`frontend/src/`、`README.md` |

> 说明：本项目为个人独立完成。后端严格分层实现，前端用于接口调用与现场演示。

---

## 三、技术栈

| 层次 | 技术 | 版本 |
|------|------|------|
| 语言 | Java | JDK 21 |
| 后端框架 | Spring Boot | 3.2.5 |
| 安全框架 | Spring Security | 6.2.x（随 Boot） |
| ORM | MyBatis-Plus | 3.5.5 |
| 数据库 | MySQL | 8.x / 9.x（本地为 9.7） |
| 认证 | JWT（jjwt） | 0.12.5 |
| 接口文档 | SpringDoc OpenAPI | 2.3.0 |
| 构建 | Maven | 3.9.x |
| 前端 | Vue 3 + Vite | Vue 3.4 / Vite 5 |
| 前端 UI | Element Plus | 2.7.x |
| 前端请求 | Axios | 1.6.x |
| 缓存 | — （未使用 Redis，Token 黑名单存数据库表实现） |
| 版本管理 | Git | — |

---

## 四、系统架构

### 4.1 总体架构图

```mermaid
flowchart LR
    Browser[浏览器 / Postman] -->|HTTP + Bearer Token| Frontend[前端 Vue 3<br/>Element Plus]
    Frontend -->|/api 代理| Backend[后端 Spring Boot 3<br/>Controller → Service → Mapper]
    Backend -->|JDBC| DB[(MySQL 9.x)]
    Backend -.->|接口文档| Swagger[Swagger UI]
```

### 4.2 后端分层与包结构

```mermaid
flowchart TB
    subgraph Controller[接口层 controller]
        C1[AuthController]
        C2[UserController]
        C3[RoleController]
        C4[DeviceController]
        C5[OrderController]
    end
    subgraph Service[业务层 service]
        S1[AuthService]
        S2[SysUserService]
        S3[SysRoleService]
        S4[DeviceService]
        S5[MaintenanceOrderService]
    end
    subgraph Mapper[数据层 mapper]
        M1[(MyBatis-Plus BaseMapper + 自定义关联查询)]
    end
    subgraph Entity[entity / dto / vo]
        E1[DO 数据库实体]
        E2[DTO 请求对象 + @Valid]
        E3[VO 响应对象]
    end
    subgraph Security[安全模块 security]
        SEC1[JwtUtils]
        SEC2[JwtAuthenticationFilter]
        SEC3[UserDetailsServiceImpl 实时加载权限]
        SEC4[TokenBlacklistService]
    end
    Controller -->|@PreAuthorize 接口级鉴权| Security
    Controller --> Service
    Service --> Mapper
    Service --> Entity
    Mapper --> DB[(MySQL)]
```

包结构说明：

```
com.example.maintenance
├── MaintenanceApplication.java   启动类
├── common/          统一返回 Result、ResultCode、全局异常处理、枚举
├── config/          MyBatisPlus、Security、OpenAPI 配置
├── security/        JWT 工具、认证过滤器、Principal、黑名单、401/403 处理器
├── controller/      接口层（仅接收参数 + 返回 VO）
├── service/         业务层（业务逻辑、状态流转、数据归属校验）
├── mapper/          数据层（MyBatis-Plus BaseMapper + @Select 关联查询）
├── entity/          数据库实体 DO
├── dto/             请求对象（含 Bean Validation 校验）
└── vo/              视图对象（不返回数据库实体、不返回密码）
```

### 4.3 请求完整流程（登录 → 携带 Token → 权限校验）时序图

```mermaid
sequenceDiagram
    participant U as 浏览器
    participant F as JwtAuthenticationFilter
    participant UDS as UserDetailsServiceImpl
    participant C as Controller(@PreAuthorize)
    participant S as Service
    participant DB as MySQL
    U->>C: 1. POST /auth/login {username,password}
    C->>S: AuthenticationManager 认证
    S->>DB: 查询用户、校验密码(BCrypt)
    DB-->>S: 用户 + 角色 + 权限
    S-->>U: 2. 返回 {token, userInfo}
    U->>F: 3. 请求业务接口，Header 携带 Bearer Token
    F->>F: 校验签名/过期；检查 Token 黑名单
    F->>UDS: 4. 每次请求从数据库实时加载权限（保证即时生效）
    UDS->>DB: 查询角色、权限
    DB-->>UDS: 权限集合
    UDS-->>F: LoginUser(含 Authorities)
    F->>C: 5. 写入 SecurityContext
    C->>C: @PreAuthorize 校验接口权限（无权限→403）
    C->>S: 6. 调用业务方法
    S->>S: 数据归属校验（防水平越权）+ 状态流转校验
    S->>DB: 7. 数据访问
    DB-->>S: 结果
    S-->>C: VO
    C-->>U: 8. 统一返回 {code,message,data}
```

---

## 五、RBAC 设计

### 5.1 角色列表（≥3 个）

| 角色编码 | 角色名称 | 说明 |
|----------|----------|------|
| `admin` | 超级管理员 | 拥有全部权限 |
| `supervisor` | 车间主管 | 派单、驳回、设备管理、用户/角色管理 |
| `worker` | 维修工人 | 提交报修、处理被指派的工单 |

### 5.2 角色 × 权限矩阵（接口级权限，非"管理员/非管理员"粗粒度）

| 权限编码 | 说明 | admin | supervisor | worker |
|----------|------|:-----:|:----------:|:------:|
| `user:list` | 用户查询 | ✓ | ✓ | ✗ |
| `user:create` | 新增用户 | ✓ | ✗ | ✗ |
| `user:update` | 修改用户 | ✓ | ✗ | ✗ |
| `user:delete` | 删除用户 | ✓ | ✗ | ✗ |
| `user:assign-role` | 分配角色 | ✓ | ✗ | ✗ |
| `user:toggle-status` | 禁用/启用用户 | ✓ | ✗ | ✗ |
| `role:list` | 角色查询 | ✓ | ✓ | ✗ |
| `role:create` | 新增角色 | ✓ | ✗ | ✗ |
| `role:update` | 修改角色 | ✓ | ✗ | ✗ |
| `role:delete` | 删除角色 | ✓ | ✗ | ✗ |
| `role:assign-permission` | 分配权限 | ✓ | ✗ | ✗ |
| `permission:list` | 权限查询 | ✓ | ✓ | ✗ |
| `device:list` | 设备查询 | ✓ | ✓ | ✓ |
| `device:create` | 新增设备 | ✓ | ✓ | ✗ |
| `device:update` | 修改设备 | ✓ | ✓ | ✗ |
| `device:delete` | 删除设备 | ✓ | ✓ | ✗ |
| `order:list` | 工单查询 | ✓ | ✓ | ✓ |
| `order:create` | 提交工单 | ✓ | ✗ | ✓ |
| `order:update` | 修改工单 | ✓ | ✓ | ✓ |
| `order:delete` | 删除工单 | ✓ | ✓ | ✗ |
| `order:assign` | 派单 | ✓ | ✓ | ✗ |
| `order:complete` | 完成工单 | ✓ | ✗ | ✓ |
| `order:reject` | 驳回工单 | ✓ | ✓ | ✗ |
| `order:mine` | 我的工单 | ✓ | ✓ | ✓ |

### 5.3 权限校验在代码中的实现位置

1. **接口级强制校验**：`SecurityConfig` 标注 `@EnableMethodSecurity`，每个 Controller 方法使用 `@PreAuthorize("hasAuthority('xxx')")`，无权限返回 **403**（`AccessDeniedHandlerImpl`）。前端隐藏按钮不算，绕过前端用 Postman 直调也会被拦截。
2. **权限实时生效**：`JwtAuthenticationFilter` 每次请求都调用 `UserDetailsServiceImpl.loadUserByUsername()` **从数据库重新加载角色和权限**，不把权限写死在 Token 里。管理员修改某角色权限后，该用户下次请求即按新权限生效。
3. **退出登录失效**：`AuthService.logout()` 将当前 Token 写入 `sys_token_blacklist` 表；`JwtAuthenticationFilter` 校验时若 Token 在黑名单则直接返回 **401**，旧 Token 无法再访问。
4. **数据归属校验（防水平越权）**：`MaintenanceOrderService` 中 `getOrderAndCheckOwnership()` / `isRelatedToCurrentUser()` 校验当前用户是否为工单报修人或被指派人，普通工人修改/删除他人工单返回 403；列表查询非管理员自动限定为本人工单。
5. **密码安全**：`BCryptPasswordEncoder` 加盐哈希存储，`SysUser.password` 标注 `@JsonIgnore`，任何接口都不返回密码字段。

---

## 六、数据库设计

### 6.1 ER 图

```mermaid
erDiagram
    sys_user ||--o{ sys_user_role : "拥有"
    sys_role ||--o{ sys_user_role : "被分配给"
    sys_role ||--o{ sys_role_permission : "拥有"
    sys_permission ||--o{ sys_role_permission : "被分配给"
    device ||--o{ maintenance_order : "产生"
    sys_user ||--o{ maintenance_order : "报修 reporter"
    sys_user ||--o{ maintenance_order : "维修 assignee"
    sys_user ||--o{ sys_token_blacklist : "吊销"
```

### 6.2 表清单（共 9 张，≥8 要求）

| 表名 | 用途 | 关键字段/约束 |
|------|------|---------------|
| `sys_user` | 用户表 | username 唯一；password 存 BCrypt；status 启用/禁用；逻辑删除 |
| `sys_role` | 角色表 | role_code 唯一 |
| `sys_permission` | 权限表 | permission_code 唯一（接口级，如 `order:create`） |
| `sys_user_role` | 用户-角色关联 | 联合唯一 (user_id, role_id)，支持一用户多角色 |
| `sys_role_permission` | 角色-权限关联 | 联合唯一 (role_id, permission_id) |
| `device` | 设备档案（业务实体1） | device_code 唯一；status 正常/维修中/停用 |
| `maintenance_order` | 维修工单（业务实体2，与设备一对多） | order_code 唯一；device_id 外键关联；status 状态流转 |
| `sys_token_blacklist` | Token 黑名单 | 退出登录写入，旧 Token 失效 |
| `sys_operation_log` | 操作日志 | 记录操作人、方法、参数、IP、耗时 |

所有业务表均含 `created_at` / `updated_at`（MyBatis-Plus `MetaObjectHandler` 自动填充）。

建表脚本：`backend/src/main/resources/schema.sql`
种子数据：`backend/src/main/resources/data.sql`
一键建库：启动时 JDBC URL 带 `createDatabaseIfNotExist=true`，Spring Boot 自动执行 `schema.sql` + `data.sql`，无需手动建库。

---

## 七、功能清单

### 按角色已实现功能

**超级管理员 admin**：全部功能（用户/角色/权限/设备/工单的完整 CRUD 与状态流转）。

**车间主管 supervisor**：
- 查看全部工单、设备
- 派单（pending/rejected → assigned）、驳回（pending → rejected）
- 设备管理（增删改查）
- 查看用户、角色、权限列表

**维修工人 worker**：
- 提交报修工单（创建，状态 pending）
- 查看/修改/删除自己报修的工单
- 查看/完成被指派给自己的工单（assigned → completed）
- 查看设备档案

### 通用功能
- 注册（新用户默认 worker 最低权限角色）、登录、退出（旧 Token 失效返回 401）
- 当前用户信息接口（返回角色 + 权限列表）
- 列表分页 + 条件搜索（标题/状态/设备/关键字）
- 后端参数校验（`@Valid` + Bean Validation）+ 统一返回格式 + 全局异常处理（不暴露堆栈）
- 非法状态跳转后端拒绝

### 未完成 / 已知问题
- 操作日志表已建但未接入 AOP 自动记录（预留扩展）。
- 未使用 Redis（Token 黑名单用数据库表实现，满足任务"退出后旧 Token 返回 401"要求）。

---

## 八、接口文档

- **Swagger UI 地址**：启动后端后访问 http://localhost:8080/api/swagger-ui.html
- 基础路径：`/api`（`server.servlet.context-path: /api`）
- 认证方式：登录获取 Token，后续请求头 `Authorization: Bearer <token>`

主要接口列表：

| 模块 | 方法 | 路径 | 权限 | 说明 |
|------|------|------|------|------|
| 认证 | POST | `/auth/register` | 公开 | 注册 |
| 认证 | POST | `/auth/login` | 公开 | 登录 |
| 认证 | POST | `/auth/logout` | 登录 | 退出（Token 失效） |
| 认证 | GET | `/auth/me` | 登录 | 当前用户信息 |
| 用户 | GET/POST/PUT/DELETE | `/users` | `user:*` | 用户 CRUD（分页+搜索） |
| 用户 | PUT | `/users/{id}/status` | `user:toggle-status` | 禁用/启用 |
| 用户 | PUT | `/users/{id}/roles` | `user:assign-role` | 分配角色 |
| 角色 | GET/POST/PUT/DELETE | `/roles` | `role:*` | 角色 CRUD |
| 角色 | PUT | `/roles/{id}/permissions` | `role:assign-permission` | 分配权限 |
| 权限 | GET | `/permissions` | `permission:list` | 全部权限 |
| 设备 | GET/POST/PUT/DELETE | `/devices` | `device:*` | 设备 CRUD（分页+搜索） |
| 工单 | GET | `/orders` | `order:list` | 工单分页（标题/状态/设备筛选） |
| 工单 | GET | `/orders/mine` | `order:mine` | 我的工单 |
| 工单 | POST | `/orders` | `order:create` | 提交报修 |
| 工单 | PUT | `/orders/{id}` | `order:update` | 修改工单 |
| 工单 | DELETE | `/orders/{id}` | `order:delete` | 删除工单 |
| 工单 | PUT | `/orders/{id}/assign` | `order:assign` | 派单 |
| 工单 | PUT | `/orders/{id}/complete` | `order:complete` | 完成工单 |
| 工单 | PUT | `/orders/{id}/reject` | `order:reject` | 驳回工单 |

---

## 九、本地运行步骤

> 教师按以下步骤应能在 15 分钟内跑起来。

### 环境要求
- JDK 21（默认 JDK 8 不可用，需切换到 JDK 21）
- Maven 3.9+
- MySQL 8.x / 9.x（服务运行在 3306）
- Node.js 18+

### 1. 配置数据库密码
编辑 `backend/src/main/resources/application.yml`，把 `spring.datasource.password` 改为你的 MySQL root 密码（或设置环境变量 `MYSQL_PWD`）：
```yaml
spring:
  datasource:
    username: root
    password: 你的MySQL密码
```
> 无需手动建库：JDBC URL 含 `createDatabaseIfNotExist=true`，首次启动会自动建库、建表、插入种子数据。

### 2. 启动后端
```bash
cd backend
# Windows PowerShell 切换 JDK 21（若默认不是 21）
$env:JAVA_HOME="C:\Program Files\Microsoft\jdk-21.0.2.13-hotspot"
$env:Path="$env:JAVA_HOME\bin;$env:Path"
mvn spring-boot:run
```
启动成功后访问 http://localhost:8080/api/swagger-ui.html 验证。

### 3. 启动前端
```bash
cd frontend
npm install
npm run dev
```
浏览器自动打开 http://localhost:5173 ，Vite 已配置 `/api` 代理到后端 8080。

### 4. 登录演示
使用下方演示账号登录，验证认证、403、状态流转等功能。

---

## 十、演示账号

每个角色至少 1 个账号（密码均满足"≥6 位且含字母和数字"，数据库中为 BCrypt 哈希存储）：

| 用户名 | 密码 | 角色 | 可演示功能 |
|--------|------|------|-----------|
| `admin` | `admin123` | 超级管理员 | 全部功能、分配权限（验证权限即时生效） |
| `supervisor` | `supervisor123` | 车间主管 | 派单、驳回、设备管理 |
| `worker` | `worker123` | 维修工人 | 提交报修、完成工单 |

---

## 十一、第三方代码声明

- 未使用若依（RuoYi）、JeecgBoot、Pig 等现成全栈脚手架作为项目基础，所有权限、登录、业务代码均为自行编写。
- 参考了 `C:\Users\xiang\Downloads\MES-Springboot-master` 的设备/工单字段命名思路，但该项目为 Spring Boot 2 + Shiro + FreeMarker 的老旧单体，技术栈不符，**未复用其代码**，仅借鉴业务字段设计。
- 使用的开源组件（均通过 Maven/npm 引入，在 README 技术栈中列明）：Spring Boot、Spring Security、MyBatis-Plus、MySQL Connector/J、jjwt、SpringDoc OpenAPI、Lombok、Vue 3、Vite、Element Plus、Axios、Pinia、Vue Router。

---

## 十二、AI 使用说明与核心提示词

本项目在编码过程中使用了 AI 辅助工具。使用情况与核心提示词详见 [docs/prompts.md](docs/prompts.md)，其中列出了生成核心代码的提示词原文、对应的代码文件，以及本人所做的修改与核对。
