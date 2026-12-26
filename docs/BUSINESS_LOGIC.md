# 关键业务逻辑

## 1. RBAC 认证与鉴权

```mermaid
sequenceDiagram
    participant F as Vue 前端
    participant A as AuthController
    participant S as Spring Security
    participant R as Redis
    participant D as MySQL
    F->>A: POST /auth/login
    A->>S: AuthenticationManager.authenticate()
    S->>D: 查 sys_user / user_role / role_permission
    S-->>A: SecurityUser(userId, roles, permissions)
    A->>D: 更新 last_login_time
    A->>F: JWT(uid, roles, perms)
    F->>S: 后续请求 Bearer Token
    S->>R: 权限集合缓存 30min（首次查库后写入）
    S->>S: JwtAuthenticationFilter 注入 SecurityContext
    S->>S: @RequirePermission AOP 校验权限点（ADMIN 直通）
```

- 密码使用 `DelegatingPasswordEncoder`，初始化账号为 `{noop}123456`，生产应换 `{bcrypt}`。
- JWT 有效期默认 2 小时，密钥由 `JWT_SECRET` 环境变量注入。
- 用户角色/权限变更后调用 `CustomUserDetailsService.clearPermissionCache(username)`，避免缓存滞留。
- 前端路由 `meta.roles` 与后端权限点形成双层控制；菜单仅渲染角色可见项。

## 2. 预约咨询：排班抢锁与状态流转

```mermaid
stateDiagram-v2
    [*] --> PENDING: 学生预约
    PENDING --> CONFIRMED: 咨询师确认
    PENDING --> REJECTED: 咨询师拒绝(释放时段)
    CONFIRMED --> COMPLETED: 咨询师完成
    PENDING --> CANCELLED: 学生取消(释放时段)
    CONFIRMED --> CANCELLED: 学生取消(释放时段)
```

下单关键步骤（`AppointmentServiceImpl.book`，单事务）：

1. 读取 `counselor_schedule`，校验存在、非 `DISABLED`、状态为 `FREE`。
2. 校验时段未过期（`work_date + start_time > now`）。
3. 统计该咨询师当日 `PENDING/CONFIRMED/COMPLETED` 数量，与 `counselor_profile.max_daily` 比较，防超量接单。
4. **乐观锁抢时段**：`UPDATE counselor_schedule SET status='BOOKED', version=version+1 WHERE id=? AND version=?`。影响行数为 0 直接抛 `SCHEDULE_NOT_FREE`，并发下不会超卖。
5. 生成预约单号 `AP+yyyyMMdd+6位随机码`，落 `appointment`，清理该咨询师的排班缓存。
6. `REJECT` / `CANCEL` 时把排班状态复位为 `FREE`（同样带 version 条件），让时段重新可约。

操作权限：咨询师只能处理分配给自己的预约；学生只能取消自己的预约；管理员可处理全部。

**完成后的评价**：`COMPLETED` 状态下学生可提交 1~5 星评分与文字评论，Service 校验预约归属、状态与「单预约限一次」；评价默认公开。咨询师列表按 `counselor_id` 聚合均分与条数；评价列表统一显示「已完成咨询的学生」，不返回 `studentId`，既给后来者参考又保护评价人隐私。

## 3. 心理测评：SCL-90 计分与报告生成

规则完全由 `assessment_scale.dimension_rule` / `scoring_rule` 两份 JSON 驱动，新增量表无需改代码。

```
dimension_rule = {
  "dimensions": [
    {"code":"SOM","name":"躯体化","items":[1,4]}, ...
  ],
  "positiveThreshold": 2
}
scoring_rule = { "minScore":1, "maxScore":5, "levelByMean":{"NORMAL":1,"MILD":2,"MODERATE":3,"SEVERE":4} }
```

计算流程：

1. 从 Redis（2 小时）取量表与题目；缓存未命中回 MySQL 并回填。
2. 校验答案数 == 题目数、每道题分值必须在其 `options` 白名单内（默认 1~5）。
3. 总分 `total = Σ score`。
4. 每个因子取所辖题号分值的**均分**，保留 2 位小数；均分 `>= positiveThreshold` 记为阳性因子。
5. 等级按 `total / 题目数` 与 `levelByMean` 阈值比较：`<2 正常`、`2~3 轻度`、`3~4 中度`、`>=4 重度`。
6. 一次事务内写入 `assessment_record`、`assessment_answer`（逐题）、`assessment_report`；报告结论与建议由等级和阳性因子名拼装，并明确「仅供筛查参考，不构成医学诊断」。
7. 学生只能查看自己的报告，咨询师/管理员可查看全部。
8. `/assessment/answers/{recordId}` 返回逐题作答：题号、题干、因子、所选选项文字与分值；学生仅本人，咨询师/管理员可查看全部，便于老师针对性辅导。

> 初始化脚本放入 12 道示例题（6 因子各 2 题）以跑通全链路；补齐 90 题只需继续 INSERT `scale_question` 并同步更新 `question_count` 与 `dimension_rule.items`。

## 4. Redis 缓存策略

| Key | 内容 | TTL | 失效时机 |
| --- | --- | --- | --- |
| `mindcare:scale:{id}` | 量表元数据 | 2h | 量表配置变更时删除 |
| `mindcare:scale:questions:{id}` | 题目列表 | 2h | 题库变更时删除 |
| `mindcare:article:list:{category}:{status}:{page}:{size}:{kw}` | 资讯分页结果 | 5min | 发布/编辑/下架时按前缀清理 |
| `mindcare:article:detail:{id}` | 资讯详情 | 10min | 同上；命中时阅读量 +1 并回写缓存 |
| `mindcare:perm:{username}` | 用户权限点集合 | 30min | 角色/用户变更时单键清理 |
| `mindcare:schedule:{counselorId}` | 排班查询预留键 | - | 预约/新增/删除排班时清理 |

统一通过 `RedisUtil` 读写，序列化复用 Spring 的 `ObjectMapper`（含 JavaTimeModule），避免 `LocalDate/LocalDateTime` 序列化异常。所有缓存均为「可丢失」数据：Redis 不可用时捕获异常并降级为回源 MySQL，30 秒冷却后自动重试，缓存故障不会阻断主流程。

## 5. 匿名倾诉的身份隔离

- 发布时生成 `anonymous_no`（ANON+10 位）和 `nickname`（匿名树洞#4 位）；真实 `author_id` 只存数据库。
- Service 转 VO 时**不拷贝 `authorId`**，因此任何角色调用列表/详情接口都无法从响应还原学生身份。
- 咨询师回复默认匿名（`is_anonymous=1`），前端只显示「心理咨询师」；仅当咨询师主动选择实名时返回真实姓名。
- 回复后 `status` 置 `REPLIED`，`reply_count` 通过 `setSql("reply_count = reply_count + 1")` 自增，避免并发覆盖。
- 管理员/咨询师可隐藏不当内容（`HIDDEN`），学生列表自动过滤已隐藏条目。
- 作者本人可删除自己的倾诉（VO 返回 `own=true` 仅供前端显示按钮，不泄露 `authorId`）；删除接口在 Service 内校验归属或管理员身份，级联删除回复。
- 危机预警：发布时用关键词表（不想活/自杀/自残/跳楼/活不下去等）匹配内容，命中写入 `risk_level=HIGH` 与 `risk_hit`；普通 VO 只返回 `riskLevel` 用于展示关怀提示，`/confession/risks` 受 `confession:reply` 权限保护，仅咨询师/管理员能拿到 `authorId/姓名/电话` 做干预回溯，老师可标记 `riskHandled`。

## 6. 数据统计聚合

`StatisticsServiceImpl` 以时间窗（默认近 30 天）为条件：

- 用户总数、学生数、咨询师数：`sys_user` / `sys_user_role` 计数。
- 预约状态分布：`AppointmentMapper.countByStatus` → `GROUP BY status`。
- 测评等级分布：`AssessmentReportMapper.countByLevel` → `GROUP BY level`。
- 量表使用次数与均分：`summaryByScale` → `GROUP BY scale_id, AVG(total_score)`。
- 咨询师完成量 TOP10：`topCounselors` → `WHERE status='COMPLETED' GROUP BY counselor_id ORDER BY cnt DESC LIMIT 10`。

前端使用 ECharts 渲染两张饼图与一张柱状图。统计接口需要 `statistics` 权限点，仅咨询师与管理员可用。

## 7. 文件上传与管理

1. 前端 `FormData` 上传 → `FileController` → `FileServiceImpl`。
2. 校验非空、≤10 MB、扩展名白名单（图片/文档/压缩包）。
3. 对象名 `BUSINESS_TYPE/yyyyMMdd/UUID.ext`，写入 MinIO 桶 `mindcare`。
4. 元数据写 `sys_file`（原名、对象名、路径、URL、大小、MIME、业务类型、上传者）。
5. 删除时同时移除 MinIO 对象与数据库记录（逻辑删除）。
6. 头像、资讯封面、测评附件分别使用 `AVATAR` / `ARTICLE` / `ASSESSMENT` 业务类型归类。

## 8. 事务与并发边界

- `@Transactional(rollbackFor = Exception.class)` 覆盖：注册、用户角色重建、预约下单与审核、测评提交、资讯发布。
- 乐观锁：`counselor_schedule.version` 防并发预约；咨询师日接单上限作为第二道闸门。
- 阅读量、回复数使用 SQL 自增而非「先查后写」，避免丢失更新。
- MyBatis-Plus 逻辑删除字段 `deleted` 统一在 `BaseEntity`，所有查询自动附带 `deleted=0`。
