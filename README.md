# 心理健康管理系统（Mind Care）

> 面向高校心理健康场景的前后端分离系统：覆盖学生、心理咨询师、管理员三类角色，集成**心理测评、咨询预约、匿名倾诉与危机预警、心理资讯、数据统计、文件服务**等模块。

## 技术栈

| 层 | 选型 |
| --- | --- |
| 后端 | Java 17 · Spring Boot 3.2 · Spring Security · JJWT 0.12 · MyBatis-Plus 3.5 · Spring Validation · Spring AOP |
| 存储 | MySQL 8.0（20 张表）· Redis（缓存 + 权限）· MinIO（对象存储，可降级本地） |
| 前端 | Vue 3.4 · Vite 5 · Element Plus · Pinia · Vue Router · Axios · ECharts |
| 接口文档 | Knife4j / OpenAPI 3（`http://localhost:8080/api/doc.html`） |

## 功能模块

**学生**
- 注册 / 登录、个人中心（头像上传）
- 心理测评：SCL-90 / SAS / SDS / 大学生压力量表在线作答 → 自动计分 → 生成报告
- 预约咨询：按咨询师、排班、空闲时段预约；取消释放时段；完成后 1~5 星评价
- 匿名倾诉：匿名发布、身份隔离、查看咨询师回复
- 心理资讯：分类、检索、阅读

**心理咨询师**
- 排班与预约处理（确认 / 拒绝 / 完成）
- 查看学生测评结果与逐题作答
- 回复匿名倾诉；接收危机预警提醒并标记介入

**管理员**
- 用户管理（分页检索、角色分配、咨询师认证审核、禁用 / 删除）
- 量表管理：新增 / 编辑量表、增删题目、启用 / 停用（计分与因子规则按题目自动生成）
- 资讯管理、数据统计看板（用户 / 预约 / 报告汇总、状态与等级分布、量表均分、咨询师 TOP10）
- 超级管理员：管理员注册邀请码、管理层账号保护（禁止误删自身）

## 架构

```
Vue 3 SPA（Vite · Element Plus · Pinia · Router · ECharts）
        │  /api  （Axios + Authorization: Bearer <JWT>）
        ▼
Controller × 8（49 个 REST 接口）
        ▼
Service（业务规则 / 事务边界）
   ├── Spring Security 过滤链：JwtAuthenticationFilter → SecurityContext
   │        └── @RequirePermission 注解 + AOP 校验权限点（管理员直通）
   ├── MyBatis-Plus Mapper → MySQL 8.0（18 张业务表 + 2 张扩展表）
   ├── Redis：资讯 / 量表 / 权限集合缓存（不可用时自动降级回源）
   └── MinIO：文件上传（无 MinIO 时降级本地 uploads/，接口不变）
```

## 设计亮点

- **RBAC 鉴权**：`sys_user / sys_role / sys_permission / sys_user_role / sys_role_permission` 五表；JWT 有效期 2h；权限集合缓存 Redis 30 分钟，角色或权限变更即清缓存；前端路由 `meta.roles` 与后端权限点双层控制。
- **预约并发控制**：`counselor_schedule` 采用乐观锁（`UPDATE ... SET status='BOOKED', version=version+1 WHERE id=? AND version=?`），影响行数为 0 即失败，并发下不超卖；单事务内完成「校验时段 → 校验日上限 → 抢锁 → 生成单号 → 清缓存」；取消 / 拒绝时带 version 条件复位时段。
- **JSON 驱动的量表计分**：`assessment_scale.dimension_rule / scoring_rule` 描述因子与计分规则，新增量表无需改代码；测评报告按等级控制可见范围（正常结果仅学生可见，需关注结果推送教师端）。
- **匿名与危机预警**：匿名倾诉对外不暴露作者身份；发布时识别极端关键词，学生端给关怀提示，高风险内容在咨询师 / 管理员登录时弹窗提醒（每会话一次）并可标记介入、回溯。
- **容错降级**：未安装 Redis / MinIO 的环境也能跑——缓存不可用自动回源 MySQL（30 秒后重试），文件存储自动降级本地目录，部署到完整环境后无需改代码。

## 项目结构

```
.
├── sql/
│   ├── init.sql                     # 建库建表 + RBAC / 量表 / 资讯初始化数据（18 张表）
│   ├── add_counselors.sql           # 追加咨询师与可预约时段
│   ├── add_assessment_scales.sql    # 追加 SAS / SDS / 压力量表与权限
│   ├── add_review_and_risk.sql      # 咨询评价表 + 倾诉风险预警字段
│   └── add_super_admin.sql          # 超级管理员角色 + 邀请码配置表
├── docs/
│   ├── API.md                       # 全量接口定义
│   └── BUSINESS_LOGIC.md            # 关键业务逻辑（含时序图 / 状态图）
├── scripts/                         # 一键启动 / 停止 / 环境体检（PowerShell）
├── mind-care-backend/               # Spring Boot 后端（115 个 Java 类）
│   └── src/main/java/com/mindcare/{common,config,security,entity,mapper,dto,vo,service,controller}
└── mind-care-frontend/              # Vue 3 前端（10 个页面）
    └── src/{api,router,store,utils,layout,views}
```

## 快速开始

**前置**：JDK 17+、Maven、Node.js 18+、MySQL 8（Redis / MinIO 可选，不装会自动降级）。

```bash
# 1. 初始化数据库（自动建 mind_care 库与表，并写入演示账号）
mysql -uroot -p < sql/init.sql
# 扩展脚本按需导入（追加量表 / 咨询师 / 评价与风险 / 超管）
mysql -uroot -p mind_care < sql/add_assessment_scales.sql

# 2. 后端
cd mind-care-backend
mvn spring-boot:run          # 默认 8080，接口前缀 /api，文档 /api/doc.html

# 3. 前端
cd mind-care-frontend
npm install && npm run dev   # http://localhost:5173（/api 已代理到 8080）
```

**演示账号**（密码统一 `123456`）：`admin`（管理员）、`teacher01`~`teacher04`（咨询师）、`20240001`（学生）。

**环境变量覆盖**：`DB_HOST / DB_PORT / DB_NAME / DB_USER / DB_PASSWORD`、`REDIS_HOST / REDIS_PORT / REDIS_PASSWORD`、`JWT_SECRET / JWT_EXPIRATION`、`MINIO_ENDPOINT / MINIO_ACCESS_KEY / MINIO_SECRET_KEY / MINIO_BUCKET`。

> Windows 下可用 VSCode 的「启动项目 / 停止项目」任务（`Ctrl+Shift+B`）或 `scripts/start.ps1`、`scripts/停止项目.bat` 一键起停；`scripts/检查环境.bat` 可检查 JDK / Node / Maven / MySQL / 端口。

## 接口文档

- 在线：启动后访问 `http://localhost:8080/api/doc.html`（Knife4j）
- 离线：[docs/API.md](docs/API.md)（49 个接口的方法、路径、权限点与请求体）
- 业务规则：[docs/BUSINESS_LOGIC.md](docs/BUSINESS_LOGIC.md)（RBAC 时序、预约状态机、SCL-90 计分、缓存策略等）

## 验证

- 后端 `mvn -DskipTests package` 通过，产出可执行 jar
- 前端 `npm run build` 通过

## 已知限制

1. SCL-90 初始化脚本内置 12 道示例题（覆盖 6 个因子）用于跑通计分链路；生产需补齐 90 题。
2. 初始化账号使用 `{noop}123456` 便于本地启动，生产务必改用 `{bcrypt}` 并设置高强度 `JWT_SECRET`。
3. MinIO 演示配置开放了桶的公开读策略，生产建议改为预签名 URL。
4. 尚未接入短信 / 邮箱验证、密码找回、咨询记录归档与敏感词审核。
5. 测评报告为筛查参考，不构成医学诊断；界面与报告文案已明确提示。
