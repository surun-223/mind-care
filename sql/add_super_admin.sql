-- 超级管理员 + 管理员注册邀请码 + 防误删保护
USE mind_care;

-- 1. 新增 SUPER_ADMIN 角色
INSERT INTO sys_role (id, role_code, role_name, description, sort)
VALUES (4, 'SUPER_ADMIN', '超级管理员', '拥有最高权限，可管理普通管理员，不可被普通管理员删除', 4)
ON DUPLICATE KEY UPDATE role_name = '超级管理员', description = VALUES(description), status = 1;

-- SUPER_ADMIN 继承 ADMIN 的全部权限
INSERT IGNORE INTO sys_role_permission (role_id, permission_id)
SELECT 4, permission_id FROM sys_role_permission WHERE role_id = 3 AND deleted = 0;

-- 2. 把内置 admin 升级为超级管理员（保留原 ADMIN 角色，双角色）
INSERT IGNORE INTO sys_user_role (user_id, role_id) VALUES (1, 4);

-- 3. 系统配置表：存放管理员注册邀请码
CREATE TABLE IF NOT EXISTS sys_config (
  id BIGINT NOT NULL AUTO_INCREMENT,
  config_key VARCHAR(64) NOT NULL COMMENT '配置键',
  config_value VARCHAR(255) DEFAULT NULL COMMENT '配置值',
  remark VARCHAR(255) DEFAULT NULL,
  create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted TINYINT DEFAULT 0,
  PRIMARY KEY (id),
  UNIQUE KEY uk_config_key (config_key, deleted)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='系统配置';

-- 默认邀请码：MindCare@2027（超管可在前端修改）
INSERT INTO sys_config (config_key, config_value, remark)
VALUES ('admin_register_code', 'MindCare@2027', '管理员注册邀请码，仅超级管理员可查看与修改')
ON DUPLICATE KEY UPDATE config_value = 'MindCare@2027';
