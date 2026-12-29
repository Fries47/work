# AI 使用说明与核心提示词

## AI 工具
本项目在开发过程中使用了 **Trae 智能编程助手**（基于大语言模型）辅助编码，涵盖需求分析、后端分层实现、安全模块、RBAC、业务模块、前端页面与文档生成。所有 AI 生成的代码均经过本人阅读、核对与必要修改后才纳入项目。

## 使用范围
| 模块 | 是否使用 AI | 说明 |
|------|:---:|------|
| 需求分析与技术选型 | 是 | 梳理任务书要求，确定设备维护工单题目与技术栈 |
| 后端骨架与配置 | 是 | 生成 pom.xml、application.yml、启动类、MyBatis-Plus/Swagger 配置 |
| 安全模块（JWT/Security） | 是 | 生成 JWT 工具、认证过滤器、SecurityConfig、Token 黑名单 |
| RBAC 模块 | 是 | 生成用户/角色/权限的 Service 与 Controller、分配接口 |
| 业务模块（设备/工单） | 是 | 生成 CRUD、状态流转校验、数据归属校验 |
| 数据库脚本 | 是 | 生成 schema.sql / data.sql；BCrypt 哈希由 Node 生成后人工填入 |
| 前端页面 | 是 | 生成 Vue 3 页面、请求封装、路由 |
| README 与文档 | 是 | 生成含 Mermaid 图的文档；本人核对与补充 |

## 核心提示词（原文）与对应文件

> 以下为生成各模块核心代码时使用的提示词原文摘录，以及本人对生成结果所做的修改/核对。

### 1. 需求分析与项目设计
**提示词**：
> "任务书要求用 Vue 3 + Spring Boot 3 做带 RBAC 和登录的前后端分离系统，后端为主。我选工业互联网的设备维护工单系统，MySQL + MyBatis-Plus。帮我设计数据库表（含 RBAC 5 张表 + 业务表，共 ≥8 张）、角色权限矩阵、工单状态流转，要满足：注册登录退出（退出旧 Token 401）、接口级权限后端校验 403、权限即时生效、数据归属防越权、跨角色状态流转非法跳转拒绝、分页搜索、统一返回和全局异常。给出表结构和权限清单。"

**对应产出**：`schema.sql`、`data.sql`、README 第五/六章。
**本人修改**：根据实际演示需要调整了种子数据的工单状态分布，确保覆盖 pending/assigned/completed 三种状态用于现场演示。

### 2. 安全模块 — JWT 与认证过滤器
**提示词**：
> "用 Spring Boot 3 + Spring Security 6 + jjwt 0.12 实现无状态 JWT 认证。要求：1) 登录返回 Token；2) 每次请求从数据库重新加载用户权限（不写死在 Token 里），保证管理员改权限后即时生效；3) 退出登录把 Token 加入数据库黑名单，旧 Token 再访问返回 401；4) 未登录 401、无权限 403 统一 JSON 返回；5) 用 @EnableMethodSecurity + @PreAuthorize 做接口级权限。给出 JwtUtils、JwtAuthenticationFilter、UserDetailsServiceImpl、SecurityConfig、黑名单服务、401/403 处理器的完整代码。"

**对应文件**：
- `security/JwtUtils.java`
- `security/JwtAuthenticationFilter.java`
- `security/UserDetailsServiceImpl.java`
- `security/TokenBlacklistService.java`
- `security/AuthenticationEntryPointImpl.java`、`security/AccessDeniedHandlerImpl.java`
- `config/SecurityConfig.java`

**本人修改**：核对了 jjwt 0.12 的新 API（`Jwts.parser().verifyWith(key)`）；确认黑名单查询带 `expire_time > now` 条件；在过滤器中黑名单命中时直接写 401 并 return，避免继续放行。

### 3. RBAC — 用户/角色/权限管理
**提示词**：
> "实现用户管理（增删改查、禁用启用、分配角色）和角色管理（增删改查、分配权限）的后端接口，用 MyBatis-Plus。要求严格分层 Controller→Service→Mapper，用 DTO/VO 不返回实体，不返回密码。分页查询支持关键字搜索。分配角色/权限用先删后插。不允许删除超级管理员和禁用自己。Controller 加 @PreAuthorize。给出 Service 和 Controller 代码。"

**对应文件**：
- `service/SysUserService.java`、`controller/UserController.java`
- `service/SysRoleService.java`、`controller/RoleController.java`
- `service/SysPermissionService.java`、`controller/PermissionController.java`

**本人修改**：在 `SysUserService` 中增加了批量填充角色信息（`fillRoles`）避免 N+1 查询；补充了"不能删除 id=1 超管"和"不能禁用当前登录账号"的校验。

### 4. 业务模块 — 工单状态流转与越权防护
**提示词**：
> "实现维修工单的后端服务。状态流转：pending 待派单 → assigned 已派单 → completed 已完成；pending → rejected 已驳回；rejected 可重新派单到 assigned；completed 是终态。用枚举定义状态，非法跳转抛业务异常。派单/驳回需要主管权限（order:assign / order:reject），完成需要维修人权限（order:complete）且只能被指派人或主管操作。数据归属校验：普通工人只能查看/修改/删除自己报修的工单，改请求里的 ID 不能越权（防水平越权）。列表分页支持标题模糊搜索、状态筛选、设备筛选、仅看本人。派单时把设备置为维修中，完成时恢复正常。给出 Service 和 Controller。"

**对应文件**：
- `service/MaintenanceOrderService.java`
- `controller/OrderController.java`
- `mapper/MaintenanceOrderMapper.java`（关联查询返回 OrderVO）

**本人修改**：将原方案中"工人查看全部列表"改为非管理员自动限定 `mineUserId`，从查询层面杜绝越权查看；补充了 `getById` 的归属校验；修复了 `selectOrderPage` 返回类型 `IPage` 与局部变量 `Page` 不匹配的编译错误。

### 5. 统一返回与全局异常处理
**提示词**：
> "设计统一接口返回格式 {code, message, data} 和全局异常处理器 @RestControllerAdvice。要处理：业务异常、参数校验异常（@Valid）、认证异常 401、授权异常 403、兜底异常，且不能把 Java 异常堆栈返回给前端，兜底只返回'系统繁忙'。给出 Result、ResultCode、BusinessException、GlobalExceptionHandler。"

**对应文件**：
- `common/Result.java`、`common/ResultCode.java`
- `common/exception/BusinessException.java`、`common/exception/GlobalExceptionHandler.java`

**本人修改**：统一了返回码枚举值；确保异常处理器返回 HTTP 状态码与业务 code 一致（401/403），前端 axios 能正确识别。

### 6. 前端页面
**提示词**：
> "用 Vue 3 + Element Plus 写前端，能调用后端接口完成演示。需要：登录注册页、带权限菜单的布局、首页、设备管理页、用户管理页（含分配角色）、角色管理页（含分配权限，用 transfer 组件）、工单管理页（表格 + 搜索筛选 + 按状态显示派单/驳回/完成按钮 + 创建/编辑对话框）。axios 封装请求拦截加 Token、响应拦截处理 401 跳转登录和 403 提示。路由守卫校验登录。给出完整代码。"

**对应文件**：
- `frontend/src/utils/request.js`、`frontend/src/router/index.js`、`frontend/src/store/user.js`
- `frontend/src/views/*.vue`、`frontend/src/layout/Layout.vue`
- `frontend/src/api/*.js`

**本人修改**：调整了 vite 代理 `/api` 到 `http://localhost:8080`；工单页按钮显示逻辑按"状态 + 权限 + 是否本人"三重判断；菜单按权限过滤（仅控制显示，后端仍强制校验）。

## 本人核对说明
所有 AI 生成代码均经过以下核对后才纳入：
1. 编译验证：后端执行 `mvn clean compile` 通过（JDK 21）；前端 `npm install` + `vite build` 通过。
2. 安全核对：确认密码 BCrypt 存储、`@JsonIgnore` 不返回密码、退出后旧 Token 实测 401、无权限实测 403。
3. 业务核对：用 Postman 验证状态流转非法跳转被拒绝、普通工人改他人工单 ID 返回 403。
4. 文档核对：README 描述与实际代码一致，接口列表与 Controller 映射一致。
