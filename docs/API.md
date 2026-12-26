# 接口定义

统一前缀：`/api`　认证方式：`Authorization: Bearer <JWT>`
统一响应：`{ "code": 200, "message": "操作成功", "data": ..., "timestamp": "..." }`
分页响应 `data`：`{ "records": [], "total": 0, "page": 1, "size": 10 }`

权限列中「登录」表示任意已认证用户；「权限点」由 `@RequirePermission` + Redis 缓存的角色权限校验。

## 1. 认证 `/auth`

| 方法 | 路径 | 权限 | 请求 | 说明 |
| --- | --- | --- | --- | --- |
| POST | `/auth/login` | 公开 | `{username, password}` | 返回 token、userId、roles、permissions |
| POST | `/auth/register` | 公开 | `{username, password(≥6), realName, phone, email, roleCode, inviteCode?}` | 真实姓名与手机号为必填身份信息；`roleCode` 允许 STUDENT / COUNSELOR / ADMIN；咨询师自动进入待认证（`certification=1`）；注册 ADMIN 时 `inviteCode` 必填且须与超管设置的邀请码一致 |
| GET | `/auth/me` | 登录 | - | 刷新当前用户角色与权限（前端路由守卫使用） |
| POST | `/auth/password` | 登录 | `{oldPassword, newPassword}` | 修改密码 |
| PUT | `/auth/profile` | 登录 | `{realName, phone, email, avatar}` | 自助修改个人资料；允许清空邮箱/头像 |

登录响应示例：

```json
{ "code": 200, "data": {
  "token": "eyJhbGciOiJIUzI1NiJ9...", "userId": 3, "username": "20240001",
  "realName": "张同学", "roles": ["STUDENT"],
  "permissions": ["appointment:book", "assessment:take", "article", "confession"]
}}
```

## 2. 用户管理 `/user`（管理员）

| 方法 | 路径 | 权限 | 请求 | 说明 |
| --- | --- | --- | --- | --- |
| GET | `/user/page?page=1&size=10&keyword=&status=&certification=` | `user:list` | query | 分页，返回 `roles[]`；`certification=1` 可筛出待认证咨询师 |
| PUT | `/user` | `user:edit` | `{id, realName, phone, email, avatar, status, certification, roleCodes[]}` | 更新用户并重建角色关联，清权限缓存 |
| DELETE | `/user/{id}` | `user:edit` | - | 逻辑删除并移除角色关联 |
| PUT | `/user/certify/{id}?certification=2` | `user:edit` | query | 0未认证 / 1待审核 / 2已认证 |
| GET | `/user/permissions` | `user:list` | - | 权限树数据源 |
| GET | `/user/admin-code` | `user:list` + 超管 | - | 查看管理员注册邀请码 |
| PUT | `/user/admin-code` | `user:edit` + 超管 | `{code}` | 修改管理员注册邀请码 |

**角色层级与防误删**：内置 `admin` 账号同时拥有 ADMIN 与 SUPER_ADMIN 角色。规则：①任何人都不能删除/编辑自己；②普通管理员不能删除或编辑超级管理员；③只有超级管理员能授予/剥夺 SUPER_ADMIN 角色；④超级管理员可以管理普通管理员与学生。前端用户管理页对无权操作的按钮做了禁用。

## 3. 预约咨询 `/appointment`

| 方法 | 路径 | 权限 | 请求 | 说明 |
| --- | --- | --- | --- | --- |
| GET | `/appointment/counselors` | 登录 | - | 已认证且启用的咨询师列表（姓名、职称、擅长、办公室、未来 30 天可约时段数） |
| GET | `/appointment/schedules?counselorId=&startDate=&endDate=` | 登录 | query | 仅返回 `FREE` 时段，默认今天起 30 天 |
| POST | `/appointment/schedule` | 登录（咨询师/管理员） | `{counselorId?, workDate, startTime, endTime}` | 新增排班，时段重叠返回 409 |
| DELETE | `/appointment/schedule/{id}` | 登录 | - | 仅可删除空闲时段 |
| POST | `/appointment/book` | `appointment:book` | `{scheduleId, reason}` | 乐观锁抢时段，返回预约 ID |
| GET | `/appointment/page?page&size&status` | 登录 | query | 学生看自己/咨询师看自己/管理员看全部 |
| POST | `/appointment/audit` | `appointment:audit` | `{id, action, reason}` | `CONFIRM`/`REJECT`/`COMPLETE`/`CANCEL` |
| GET | `/appointment/{id}` | 登录 | - | 预约详情 |
| POST | `/appointment/review` | 登录 | `{appointmentId, rating(1~5), content}` | 学生为已完成预约打分评价，单预约限一次 |
| GET | `/appointment/reviews/{counselorId}` | 登录 | - | 咨询师公开评价列表（学生显示「已完成咨询的学生」，不泄露身份） |

状态机：`PENDING → CONFIRMED → COMPLETED`；`PENDING/CONFIRMED → REJECTED/CANCELLED`，拒绝/取消自动释放时段。

## 4. 心理测评 `/assessment`

| 方法 | 路径 | 权限 | 请求 | 说明 |
| --- | --- | --- | --- | --- |
| GET | `/assessment/scales` | 登录 | - | 启用量表列表（当前内置 SCL-90、SAS、SDS、大学生压力量表） |
| GET | `/assessment/scale/{id}` | 登录 | - | 量表 + 题目 + 选项，Redis 缓存 2 小时 |
| POST | `/assessment/scale/save` | `assessment:manage` | `{id?, scaleCode, scaleName, description, questions:[{questionNo?, content, dimension}]}` | 新建/编辑量表；选项默认 1~5 级，因子规则由题目自动生成 |
| POST | `/assessment/scale/status/{id}?status=1` | `assessment:manage` | query | 启用/停用量表，同步清缓存 |
| POST | `/assessment/submit` | `assessment:take` | `{scaleId, answers:[{questionNo, score}], durationSeconds}` | 校验完整性→计分→生成报告 |
| GET | `/assessment/reports?page&size&status` | 登录 | query | 学生仅本人（含正常）；咨询师/管理员**仅看需关注的（非 NORMAL）**，正常问卷不推送老师 |
| GET | `/assessment/report/{id}` | 登录 | - | 报告详情（因子均分、等级、建议） |
| GET | `/assessment/report/{id}/export` | 登录 | - | 下载测评报告 TXT（含报告编号/量表/学生/总分/等级/因子分/结论/建议） |
| GET | `/assessment/answers/{recordId}` | 登录 | - | 逐题作答（题号/题干/因子/所选选项文字/分值）；学生仅本人，咨询师/管理员可查看全部 |

提交响应示例：

```json
{ "code": 200, "data": {
  "recordId": 12, "reportNo": "RP20261125A1B2C3", "totalScore": 31,
  "dimensionScores": {"SOM":1.5,"OBS":2.5,"INT":3.0,"DEP":1.5,"ANX":2.0,"HOS":1.5},
  "level": "MILD", "positiveItems": 2,
  "conclusion": "筛查结果提示存在轻度心理波动…", "suggestion": "可先通过规律睡眠…"
}}
```

## 5. 资讯管理 `/article`

| 方法 | 路径 | 权限 | 请求 | 说明 |
| --- | --- | --- | --- | --- |
| GET | `/article/categories` | 登录 | - | 心理科普 / 活动通知 |
| GET | `/article/list?categoryId=&page=&size=&keyword=&status=` | 登录 | query | 默认 `status=PUBLISHED`，Redis 缓存 5 分钟 |
| GET | `/article/{id}` | 登录 | - | 详情，阅读量 SQL 自增，缓存 10 分钟 |
| POST | `/article/save` | `article:publish` | `{id?, categoryId, title, summary, content, coverImage, source, status, isTop}` | 新建或编辑，清缓存 |
| POST | `/article/offline/{id}` | `article:publish` | - | 下架并清缓存 |

## 6. 匿名倾诉 `/confession`

| 方法 | 路径 | 权限 | 请求 | 说明 |
| --- | --- | --- | --- | --- |
| POST | `/confession/publish` | 登录 | `{content, moodTags}` | `moodTags` 为 JSON 字符串数组 |
| GET | `/confession/list?page&size&status&keyword` | 登录 | query | 返回 VO 不含 `authorId` |
| GET | `/confession/{id}` | 登录 | - | 含回复列表，附加 `own` 标记（不返回 `authorId`） |
| DELETE | `/confession/{id}` | 登录 | - | 作者本人删除自己的倾诉（管理员可删除违规内容），级联删除回复 |
| GET | `/confession/my-risk` | 登录 | - | 当前用户自己发布的高风险倾诉，用于登录后的关怀提醒 |
| GET | `/confession/risks` | `confession:reply` | - | 命中危机关键词的倾诉列表，含可回溯的学生姓名/电话，仅老师可见 |
| POST | `/confession/risk/{id}/handle` | `confession:reply` | - | 标记该风险倾诉已由老师介入处理 |
| POST | `/confession/reply` | `confession:reply` | `{confessionId, content, isAnonymous}` | 咨询师回复，状态置 REPLIED |
| POST | `/confession/hide/{id}` | `confession:reply` | - | 隐藏不当内容 |

## 7. 数据统计 `/statistics`

| 方法 | 路径 | 权限 | 请求 | 说明 |
| --- | --- | --- | --- | --- |
| GET | `/statistics/overview?start=&end=` | `statistics` | query | 默认近 30 天；用户数、预约数、报告数、状态/等级分布、量表均分、TOP10 咨询师 |

## 8. 文件管理 `/file`

| 方法 | 路径 | 权限 | 请求 | 说明 |
| --- | --- | --- | --- | --- |
| POST | `/file/upload?businessType=AVATAR` | 登录 | `multipart/form-data` | 白名单扩展名，单文件 ≤10 MB；优先存 MinIO，不可用时自动降级本地 `uploads/`，返回 `url` |
| GET | `/file/list?businessType=` | 登录 | query | 文件元数据列表 |
| DELETE | `/file/{id}` | 登录 | - | 同步删除 MinIO 对象与元数据 |

## 错误码

| code | 含义 |
| --- | --- |
| 200 | 成功 |
| 400 / 401 / 403 / 404 / 409 / 500 | 参数错误 / 未登录 / 无权限 / 不存在 / 业务冲突 / 系统错误 |
| 10001~10004 | 用户不存在 / 密码错误 / 账号禁用 / 验证码过期 |
| 20001~20004 | 时段被占 / 时段已过 / 状态非法 / 无操作权限 |
| 30001~30003 | 量表不存在 / 作答不完整 / 分值非法 |
| 40001 | 资讯不存在 |
| 50001 | 倾诉内容不存在 |
| 60001 / 60002 | 文件类型禁止 / 文件过大 |

接口调试：启动后端后访问 `http://localhost:8080/api/doc.html`，先调用 `/auth/login` 获取 token，再点击右上角「Authorize」填入 `Bearer <token>`。
