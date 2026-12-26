-- =============================================================================
-- 心理健康管理系统 mind_care 初始化脚本
-- MySQL 8.0+ / utf8mb4
-- 说明：所有业务表统一包含 id、create_time、update_time、deleted 四个基础字段，
--       与后端 BaseEntity 对应；deleted 为 MyBatis-Plus 逻辑删除字段。
-- =============================================================================

CREATE DATABASE IF NOT EXISTS mind_care DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
USE mind_care;

-- ---------------------------- 1. RBAC 权限模型 ----------------------------
CREATE TABLE sys_user (
  id            BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
  username      VARCHAR(64)  NOT NULL COMMENT '登录账号（学号/工号）',
  password      VARCHAR(128) NOT NULL COMMENT '密码，DelegatingPasswordEncoder 格式：{noop}xxx 或 {bcrypt}xxx',
  real_name     VARCHAR(64)  DEFAULT NULL COMMENT '真实姓名',
  phone         VARCHAR(20)  DEFAULT NULL COMMENT '手机号',
  email         VARCHAR(128) DEFAULT NULL COMMENT '邮箱',
  avatar        VARCHAR(255) DEFAULT NULL COMMENT '头像 URL（文件服务返回）',
  gender        TINYINT      DEFAULT 0 COMMENT '0未知 1男 2女',
  status        TINYINT      NOT NULL DEFAULT 1 COMMENT '1启用 0禁用 2待认证',
  certification TINYINT      NOT NULL DEFAULT 0 COMMENT '咨询师认证状态：0未认证 1待审核 2已认证',
  last_login_time DATETIME   DEFAULT NULL,
  create_time   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_time   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted       TINYINT      NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  UNIQUE KEY uk_user_username (username, deleted),
  KEY idx_user_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='系统用户';

CREATE TABLE sys_role (
  id          BIGINT      NOT NULL AUTO_INCREMENT,
  role_code   VARCHAR(32) NOT NULL COMMENT 'STUDENT / COUNSELOR / ADMIN',
  role_name   VARCHAR(64) NOT NULL,
  description VARCHAR(255) DEFAULT NULL,
  sort        INT         DEFAULT 0,
  status      TINYINT     NOT NULL DEFAULT 1,
  create_time DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted     TINYINT     NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  UNIQUE KEY uk_role_code (role_code, deleted)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='角色';

CREATE TABLE sys_permission (
  id              BIGINT      NOT NULL AUTO_INCREMENT,
  parent_id       BIGINT      NOT NULL DEFAULT 0 COMMENT '父节点 0=顶级',
  permission_code VARCHAR(64) NOT NULL COMMENT '菜单标识或权限点，如 appointment:book',
  permission_name VARCHAR(64) NOT NULL,
  type            TINYINT     NOT NULL COMMENT '1目录 2菜单 3按钮/接口',
  path            VARCHAR(128) DEFAULT NULL COMMENT '前端路由',
  component       VARCHAR(128) DEFAULT NULL COMMENT '前端组件',
  icon            VARCHAR(64)  DEFAULT NULL,
  sort            INT          DEFAULT 0,
  status          TINYINT      NOT NULL DEFAULT 1,
  create_time DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted     TINYINT     NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  UNIQUE KEY uk_permission_code (permission_code, deleted)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='权限点/菜单';

CREATE TABLE sys_user_role (
  id          BIGINT NOT NULL AUTO_INCREMENT,
  user_id     BIGINT NOT NULL,
  role_id     BIGINT NOT NULL,
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted     TINYINT NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  UNIQUE KEY uk_user_role (user_id, role_id, deleted)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户-角色关联';

CREATE TABLE sys_role_permission (
  id            BIGINT NOT NULL AUTO_INCREMENT,
  role_id       BIGINT NOT NULL,
  permission_id BIGINT NOT NULL,
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted     TINYINT NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  UNIQUE KEY uk_role_permission (role_id, permission_id, deleted)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='角色-权限关联';

-- ---------------------------- 2. 咨询师与预约 ----------------------------
CREATE TABLE counselor_profile (
  id              BIGINT NOT NULL AUTO_INCREMENT,
  user_id         BIGINT NOT NULL COMMENT '关联 sys_user.id',
  title           VARCHAR(64)  DEFAULT NULL COMMENT '职称，如 国家二级心理咨询师',
  specialties     VARCHAR(255) DEFAULT NULL COMMENT '擅长方向，逗号分隔：学业压力,情绪管理',
  introduction    TEXT         DEFAULT NULL COMMENT '个人简介',
  office          VARCHAR(128) DEFAULT NULL COMMENT '咨询室地点',
  experience_years INT         DEFAULT 0,
  max_daily       INT         NOT NULL DEFAULT 8 COMMENT '每日最大预约数',
  status          TINYINT     NOT NULL DEFAULT 1 COMMENT '1接单 0停诊',
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted     TINYINT NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  UNIQUE KEY uk_counselor_user (user_id, deleted)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='咨询师档案';

CREATE TABLE counselor_schedule (
  id           BIGINT     NOT NULL AUTO_INCREMENT,
  counselor_id BIGINT     NOT NULL,
  work_date    DATE       NOT NULL,
  start_time   TIME       NOT NULL,
  end_time     TIME       NOT NULL,
  status       VARCHAR(16) NOT NULL DEFAULT 'FREE' COMMENT 'FREE空闲 BOOKED已约 DISABLED停用',
  version      INT        NOT NULL DEFAULT 0 COMMENT '乐观锁',
  remark       VARCHAR(255) DEFAULT NULL,
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted     TINYINT NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  KEY idx_schedule_query (counselor_id, work_date, status, deleted),
  KEY idx_schedule_unique_slot (counselor_id, work_date, start_time, deleted)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='咨询师可预约时段';

CREATE TABLE appointment (
  id             BIGINT      NOT NULL AUTO_INCREMENT,
  appointment_no VARCHAR(32) NOT NULL COMMENT '预约单号 AP+yyyyMMdd+6位序列',
  student_id     BIGINT      NOT NULL,
  counselor_id   BIGINT      NOT NULL,
  schedule_id    BIGINT      NOT NULL,
  appointment_date DATE      NOT NULL,
  time_slot      VARCHAR(32) NOT NULL COMMENT '展示用 09:00-09:50',
  reason         VARCHAR(500) DEFAULT NULL COMMENT '咨询诉求摘要',
  status         VARCHAR(16) NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING待确认 CONFIRMED已确认 COMPLETED已完成 CANCELLED已取消 REJECTED已拒绝',
  cancel_reason  VARCHAR(255) DEFAULT NULL,
  confirm_time   DATETIME    DEFAULT NULL,
  complete_time  DATETIME    DEFAULT NULL,
  remark         VARCHAR(255) DEFAULT NULL COMMENT '咨询师备注',
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted     TINYINT NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  UNIQUE KEY uk_appointment_no (appointment_no),
  KEY idx_appointment_student (student_id, status, create_time),
  KEY idx_appointment_counselor (counselor_id, appointment_date, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='预约咨询单';

-- ---------------------------- 3. 心理测评 ----------------------------
CREATE TABLE assessment_scale (
  id            BIGINT      NOT NULL AUTO_INCREMENT,
  scale_code    VARCHAR(32) NOT NULL COMMENT 'SCL90 / SAS / SDS',
  scale_name    VARCHAR(128) NOT NULL,
  description   TEXT        DEFAULT NULL,
  question_count INT        NOT NULL DEFAULT 0,
  scoring_rule  TEXT        DEFAULT NULL COMMENT 'JSON：计分映射与总分算法',
  dimension_rule TEXT       DEFAULT NULL COMMENT 'JSON：因子题号与阈值配置',
  status        TINYINT     NOT NULL DEFAULT 1 COMMENT  '1启用 0停用',
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted     TINYINT NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  UNIQUE KEY uk_scale_code (scale_code, deleted)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='测评量表';

CREATE TABLE scale_question (
  id          BIGINT      NOT NULL AUTO_INCREMENT,
  scale_id    BIGINT      NOT NULL,
  question_no INT         NOT NULL,
  content     VARCHAR(500) NOT NULL,
  dimension   VARCHAR(64)  NOT NULL COMMENT '所属因子，如 SOM',
  option_type TINYINT      NOT NULL DEFAULT 1 COMMENT '1单选 2多选',
  options     TEXT         NOT NULL COMMENT 'JSON：[{"label":"没有","score":1}, ...]',
  sort        INT          DEFAULT 0,
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted     TINYINT NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  UNIQUE KEY uk_scale_question (scale_id, question_no, deleted)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='量表题目';

CREATE TABLE assessment_record (
  id              BIGINT      NOT NULL AUTO_INCREMENT,
  user_id         BIGINT      NOT NULL,
  scale_id        BIGINT      NOT NULL,
  total_score     INT         DEFAULT NULL,
  dimension_scores TEXT       DEFAULT NULL COMMENT 'JSON：{"SOM":1.33,...}',
  level           VARCHAR(32) DEFAULT NULL COMMENT 'NORMAL/MILD/MODERATE/SEVERE',
  duration_seconds INT        DEFAULT 0,
  submit_time     DATETIME    DEFAULT NULL,
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted     TINYINT NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  KEY idx_record_user (user_id, submit_time),
  KEY idx_record_scale_level (scale_id, level, deleted)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='测评作答记录';

CREATE TABLE assessment_answer (
  id          BIGINT NOT NULL AUTO_INCREMENT,
  record_id   BIGINT NOT NULL,
  question_id BIGINT NOT NULL,
  question_no INT    NOT NULL,
  score       INT    NOT NULL COMMENT '该题得分 1-5',
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted     TINYINT NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  UNIQUE KEY uk_record_question (record_id, question_no, deleted)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='测评答案明细';

CREATE TABLE assessment_report (
  id              BIGINT      NOT NULL AUTO_INCREMENT,
  report_no       VARCHAR(32) NOT NULL COMMENT 'RP+yyyyMMdd+6位序列',
  record_id       BIGINT      NOT NULL,
  user_id         BIGINT      NOT NULL,
  scale_id        BIGINT      NOT NULL,
  total_score     INT         NOT NULL,
  dimension_scores TEXT       NOT NULL COMMENT 'JSON 因子均分',
  level           VARCHAR(32) NOT NULL,
  positive_items  INT         DEFAULT 0 COMMENT '因子均分>=2 的阳性因子数',
  conclusion      TEXT        DEFAULT NULL,
  suggestion      TEXT        DEFAULT NULL,
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted     TINYINT NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  UNIQUE KEY uk_report_no (report_no),
  UNIQUE KEY uk_report_record (record_id, deleted)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='测评报告';

-- ---------------------------- 4. 资讯管理 ----------------------------
CREATE TABLE article_category (
  id            BIGINT      NOT NULL AUTO_INCREMENT,
  category_code VARCHAR(32) NOT NULL COMMENT 'SCIENCE科普 / NOTICE活动通知',
  category_name VARCHAR(64) NOT NULL,
  sort          INT DEFAULT 0,
  description   VARCHAR(255) DEFAULT NULL,
  status        TINYINT NOT NULL DEFAULT 1,
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted     TINYINT NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  UNIQUE KEY uk_category_code (category_code, deleted)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='资讯分类';

CREATE TABLE article (
  id           BIGINT      NOT NULL AUTO_INCREMENT,
  category_id  BIGINT      NOT NULL,
  title        VARCHAR(200) NOT NULL,
  summary      VARCHAR(500) DEFAULT NULL,
  content      LONGTEXT     NOT NULL,
  cover_image  VARCHAR(255) DEFAULT NULL COMMENT '文件服务 URL',
  author_id    BIGINT      NOT NULL,
  author_name  VARCHAR(64)  DEFAULT NULL,
  source       VARCHAR(64)  DEFAULT NULL COMMENT '来源',
  status       VARCHAR(16) NOT NULL DEFAULT 'DRAFT' COMMENT 'DRAFT/PUBLISHED/OFFLINE',
  is_top       TINYINT     NOT NULL DEFAULT 0,
  view_count   INT         NOT NULL DEFAULT 0,
  like_count   INT         NOT NULL DEFAULT 0,
  publish_time DATETIME    DEFAULT NULL,
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted     TINYINT NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  KEY idx_article_query (category_id, status, publish_time),
  KEY idx_article_hot (status, view_count)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='心理科普与活动通知';

-- ---------------------------- 5. 匿名倾诉 ----------------------------
CREATE TABLE confession (
  id          BIGINT      NOT NULL AUTO_INCREMENT,
  anonymous_no VARCHAR(32) NOT NULL COMMENT 'ANON+随机码，对外展示',
  author_id   BIGINT      NOT NULL COMMENT '真实用户ID，仅管理员可见，接口不返回',
  nickname    VARCHAR(32) NOT NULL COMMENT '树洞昵称 如 匿名树洞#3841',
  content     TEXT        NOT NULL,
  mood_tags   VARCHAR(128) DEFAULT NULL COMMENT 'JSON数组 ["焦虑","失眠"]',
  status      VARCHAR(16) NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING待回复 REPLIED已回复 HIDDEN已隐藏',
  reply_count INT         NOT NULL DEFAULT 0,
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted     TINYINT NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  UNIQUE KEY uk_confession_no (anonymous_no),
  KEY idx_confession_status (status, create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='匿名倾诉帖';

CREATE TABLE confession_reply (
  id            BIGINT NOT NULL AUTO_INCREMENT,
  confession_id BIGINT NOT NULL,
  counselor_id  BIGINT DEFAULT NULL COMMENT '回复咨询师，可为空表示系统/匿名回复',
  content       TEXT   NOT NULL,
  is_anonymous  TINYINT NOT NULL DEFAULT 1 COMMENT '咨询师是否匿名回复',
  status        TINYINT NOT NULL DEFAULT 1,
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted     TINYINT NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  KEY idx_reply_confession (confession_id, create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='倾诉回复';

-- ---------------------------- 6. 文件管理 ----------------------------
CREATE TABLE sys_file (
  id            BIGINT      NOT NULL AUTO_INCREMENT,
  original_name VARCHAR(255) NOT NULL,
  object_name   VARCHAR(255) NOT NULL COMMENT '存储对象名/文件名',
  file_path     VARCHAR(255) NOT NULL COMMENT '相对路径',
  url           VARCHAR(512) NOT NULL COMMENT '可访问 URL',
  file_size     BIGINT      NOT NULL,
  mime_type     VARCHAR(128) DEFAULT NULL,
  business_type VARCHAR(32) DEFAULT 'COMMON' COMMENT 'AVATAR/ARTICLE/ASSESSMENT/COMMON',
  uploader_id   BIGINT      DEFAULT NULL,
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted     TINYINT NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  KEY idx_file_uploader (uploader_id, create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='上传文件元数据';

-- =============================================================================
-- 初始化数据
-- 注意：开发期使用 {noop} 明文密码便于启动；生产环境务必改为 {bcrypt} 哈希。
-- =============================================================================
INSERT INTO sys_role (id, role_code, role_name, description, sort) VALUES
(1, 'STUDENT',   '学生',     '学生用户，可预约、测评、倾诉', 1),
(2, 'COUNSELOR', '心理咨询师', '咨询师，可查看排班、回复与出具报告', 2),
(3, 'ADMIN',     '管理员',   '系统管理、用户管理与数据统计', 3);

INSERT INTO sys_permission (id, parent_id, permission_code, permission_name, type, path, component, icon, sort) VALUES
(1,  0, 'system',        '系统管理',   1, '/system',      NULL,               'setting',   90),
(2,  1, 'user:list',     '用户管理',   2, '/system/user', 'system/user',      'user',      91),
(3,  1, 'user:edit',     '编辑用户',   3, NULL,           NULL,               NULL,        92),
(10, 0, 'appointment',   '预约咨询',   1, '/appointment', NULL,               'calendar',  10),
(11, 10,'appointment:book',   '在线预约', 3, NULL,       NULL,               NULL,        11),
(12, 10,'appointment:audit',  '审核预约', 3, NULL,       NULL,               NULL,        12),
(20, 0, 'assessment',    '心理测评',   1, '/assessment',  NULL,               'chart',     20),
(21, 20,'assessment:take',    '在线作答', 3, NULL,       NULL,               NULL,        21),
(30, 0, 'article',       '资讯管理',   1, '/article',     NULL,               'document',  30),
(31, 30,'article:publish',    '发布资讯', 3, NULL,       NULL,               NULL,        31),
(40, 0, 'confession',    '匿名倾诉',   1, '/confession',  NULL,               'chat',      40),
(41, 40,'confession:reply',   '回复倾诉', 3, NULL,       NULL,               NULL,        41),
(50, 0, 'statistics',    '数据统计',   1, '/statistics',  NULL,               'data',      50);

INSERT INTO sys_role_permission (role_id, permission_id) VALUES
(1,10),(1,11),(1,20),(1,21),(1,30),(1,40),
(2,10),(2,12),(2,20),(2,21),(2,40),(2,41),(2,50),
(3,1),(3,2),(3,3),(3,10),(3,20),(3,30),(3,31),(3,40),(3,50);

INSERT INTO sys_user (id, username, password, real_name, phone, status, certification) VALUES
(1, 'admin',     '{noop}123456', '系统管理员', '13800000001', 1, 0),
(2, 'teacher01', '{noop}123456', '李老师',     '13800000002', 1, 2),
(3, '20240001',  '{noop}123456', '张同学',     '13800000003', 1, 0);
INSERT INTO sys_user_role (user_id, role_id) VALUES (1,3),(2,2),(3,1);

INSERT INTO counselor_profile (id, user_id, title, specialties, introduction, office, experience_years) VALUES
(1, 2, '国家二级心理咨询师', '学业压力,情绪管理,人际关系', '从事高校心理咨询工作 8 年，擅长认知行为疗法。', '学生活动中心 305', 8);

INSERT INTO counselor_schedule (id, counselor_id, work_date, start_time, end_time, status) VALUES
(1, 2, CURDATE(),     '09:00', '09:50', 'FREE'),
(2, 2, CURDATE(),     '10:00', '10:50', 'FREE'),
(3, 2, DATE_ADD(CURDATE(), INTERVAL 1 DAY), '14:00', '14:50', 'FREE');

INSERT INTO article_category (id, category_code, category_name, sort) VALUES
(1, 'SCIENCE', '心理科普', 1),
(2, 'NOTICE',  '活动通知', 2);

INSERT INTO article (id, category_id, title, summary, content, author_id, author_name, status, publish_time) VALUES
(1, 1, '如何识别并缓解考前焦虑', '考前焦虑的正常表现与三种可操作的调节方法。', '<p>考前适度焦虑有助于发挥，但过度焦虑需要干预……</p>', 1, '系统管理员', 'PUBLISHED', NOW()),
(2, 2, '本周心理健康讲座通知', '主题：情绪管理与压力调适，欢迎同学报名参加。', '<p>时间：本周五 19:00，地点：学术报告厅。</p>', 1, '系统管理员', 'PUBLISHED', NOW());

INSERT INTO assessment_scale (id, scale_code, scale_name, description, question_count, scoring_rule, dimension_rule) VALUES
(1, 'SCL90', '症状自评量表 SCL-90', '90 个条目，10 个因子，采用 1-5 级评分。',
 12,
 '{"minScore":1,"maxScore":5,"total":"SUM","levelByMean":{"NORMAL":1,"MILD":2,"MODERATE":3,"SEVERE":4}}',
 '{"dimensions":[{"code":"SOM","name":"躯体化","items":[1,4]},{"code":"OBS","name":"强迫症状","items":[3,9]},{"code":"INT","name":"人际关系敏感","items":[6,11]},{"code":"DEP","name":"抑郁","items":[5,10]},{"code":"ANX","name":"焦虑","items":[2,7]},{"code":"HOS","name":"敌对","items":[8,12]}],"positiveThreshold":2}');

-- SCL-90 示例题库（每因子 2 题演示计分链路；生产环境补齐 90 题即可，无需改动后端代码）
INSERT INTO scale_question (scale_id, question_no, content, dimension, options, sort) VALUES
(1,1,  '头痛',                 'SOM', '[{"label":"没有","score":1},{"label":"很轻","score":2},{"label":"中等","score":3},{"label":"偏重","score":4},{"label":"严重","score":5}]',1),
(1,2,  '神经过敏，心中不踏实', 'ANX', '[{"label":"没有","score":1},{"label":"很轻","score":2},{"label":"中等","score":3},{"label":"偏重","score":4},{"label":"严重","score":5}]',2),
(1,3,  '头脑中有不必要的想法或字句盘旋', 'OBS', '[{"label":"没有","score":1},{"label":"很轻","score":2},{"label":"中等","score":3},{"label":"偏重","score":4},{"label":"严重","score":5}]',3),
(1,4,  '头晕或晕眩',           'SOM', '[{"label":"没有","score":1},{"label":"很轻","score":2},{"label":"中等","score":3},{"label":"偏重","score":4},{"label":"严重","score":5}]',4),
(1,5,  '对旁人责备求全',       'DEP', '[{"label":"没有","score":1},{"label":"很轻","score":2},{"label":"中等","score":3},{"label":"偏重","score":4},{"label":"严重","score":5}]',5),
(1,6,  '同异性相处时感到害羞不自在', 'INT', '[{"label":"没有","score":1},{"label":"很轻","score":2},{"label":"中等","score":3},{"label":"偏重","score":4},{"label":"严重","score":5}]',6),
(1,7,  '感到要赶快把事情做完', 'ANX', '[{"label":"没有","score":1},{"label":"很轻","score":2},{"label":"中等","score":3},{"label":"偏重","score":4},{"label":"严重","score":5}]',7),
(1,8,  '容易烦恼和激动',       'HOS', '[{"label":"没有","score":1},{"label":"很轻","score":2},{"label":"中等","score":3},{"label":"偏重","score":4},{"label":"严重","score":5}]',8),
(1,9,  '忘性大',               'OBS', '[{"label":"没有","score":1},{"label":"很轻","score":2},{"label":"中等","score":3},{"label":"偏重","score":4},{"label":"严重","score":5}]',9),
(1,10, '感到苦闷',             'DEP', '[{"label":"没有","score":1},{"label":"很轻","score":2},{"label":"中等","score":3},{"label":"偏重","score":4},{"label":"严重","score":5}]',10),
(1,11, '感到别人不理解您、不同情您', 'INT', '[{"label":"没有","score":1},{"label":"很轻","score":2},{"label":"中等","score":3},{"label":"偏重","score":4},{"label":"严重","score":5}]',11),
(1,12, '您的情感容易受到伤害', 'HOS', '[{"label":"没有","score":1},{"label":"很轻","score":2},{"label":"中等","score":3},{"label":"偏重","score":4},{"label":"严重","score":5}]',12);
