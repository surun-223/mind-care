-- 导师建议补充：咨询评价 + 匿名倾诉风险预警
USE mind_care;

CREATE TABLE IF NOT EXISTS appointment_review (
  id BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  appointment_id BIGINT NOT NULL COMMENT '预约ID',
  counselor_id BIGINT NOT NULL COMMENT '咨询师ID',
  student_id BIGINT NOT NULL COMMENT '学生ID',
  rating TINYINT NOT NULL COMMENT '1~5星',
  content VARCHAR(1000) DEFAULT NULL COMMENT '评价内容',
  status TINYINT DEFAULT 1 COMMENT '1公开',
  create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  deleted TINYINT DEFAULT 0 COMMENT '逻辑删除',
  PRIMARY KEY (id),
  UNIQUE KEY uk_review_appointment (appointment_id, deleted),
  KEY idx_review_counselor (counselor_id, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='咨询评价表';

-- 可重复执行：列不存在时才添加
SET @sql = (SELECT IF(COUNT(*) = 0,
  'ALTER TABLE confession ADD COLUMN risk_level VARCHAR(16) DEFAULT ''NONE'' COMMENT ''风险等级 NONE/HIGH''',
  'SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA='mind_care' AND TABLE_NAME='confession' AND COLUMN_NAME='risk_level');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @sql = (SELECT IF(COUNT(*) = 0,
  'ALTER TABLE confession ADD COLUMN risk_hit VARCHAR(255) DEFAULT NULL COMMENT ''命中的风险关键词''',
  'SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA='mind_care' AND TABLE_NAME='confession' AND COLUMN_NAME='risk_hit');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @sql = (SELECT IF(COUNT(*) = 0,
  'ALTER TABLE confession ADD COLUMN risk_handled TINYINT DEFAULT 0 COMMENT ''是否已介入处理''',
  'SELECT 1') FROM information_schema.COLUMNS WHERE TABLE_SCHEMA='mind_care' AND TABLE_NAME='confession' AND COLUMN_NAME='risk_handled');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;
