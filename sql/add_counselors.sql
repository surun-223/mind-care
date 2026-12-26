-- 追加 3 名已认证心理咨询师，用于学生端「选择咨询师」演示
USE mind_care;

INSERT INTO sys_user (id, username, password, real_name, phone, email, avatar, gender, status, certification) VALUES
(4, 'teacher02', '{noop}123456', '王静',   '13800000004', 'wangjing@mindcare.test',  NULL, 2, 1, 2),
(5, 'teacher03', '{noop}123456', '陈向阳', '13800000005', 'chenxiang@mindcare.test', NULL, 1, 1, 2),
(6, 'teacher04', '{noop}123456', '赵敏',   '13800000006', 'zhaomin@mindcare.test',   NULL, 2, 1, 2)
ON DUPLICATE KEY UPDATE real_name = VALUES(real_name), status = 1, certification = 2;

INSERT INTO sys_user_role (user_id, role_id) VALUES (4,2),(5,2),(6,2)
ON DUPLICATE KEY UPDATE role_id = 2;

INSERT INTO counselor_profile (id, user_id, title, specialties, introduction, office, experience_years, max_daily, status) VALUES
(2, 4, '国家二级心理咨询师', '情绪管理,睡眠困扰', '擅长情绪调节与睡眠问题干预，累计咨询 600+ 小时。', '学生活动中心 306', 6, 8, 1),
(3, 5, '高校心理中心专职教师', '人际关系,自我成长', '长期从事团体辅导与生涯发展咨询。',                 '学生活动中心 307', 10, 8, 1),
(4, 6, '注册心理师', '考试焦虑,亲密关系', '认知行为取向，关注考试焦虑与亲密关系议题。',           '学生活动中心 308', 5, 8, 1)
ON DUPLICATE KEY UPDATE title = VALUES(title), specialties = VALUES(specialties), status = 1;

INSERT INTO counselor_schedule (counselor_id, work_date, start_time, end_time, status, version) VALUES
(4, DATE_ADD(CURDATE(), INTERVAL 1 DAY), '09:00', '09:50', 'FREE', 0),
(4, DATE_ADD(CURDATE(), INTERVAL 1 DAY), '10:00', '10:50', 'FREE', 0),
(4, DATE_ADD(CURDATE(), INTERVAL 2 DAY), '14:00', '14:50', 'FREE', 0),
(5, DATE_ADD(CURDATE(), INTERVAL 1 DAY), '15:00', '15:50', 'FREE', 0),
(5, DATE_ADD(CURDATE(), INTERVAL 2 DAY), '10:00', '10:50', 'FREE', 0),
(6, DATE_ADD(CURDATE(), INTERVAL 1 DAY), '16:00', '16:50', 'FREE', 0),
(6, DATE_ADD(CURDATE(), INTERVAL 3 DAY), '09:00', '09:50', 'FREE', 0),
(6, DATE_ADD(CURDATE(), INTERVAL 3 DAY), '11:00', '11:50', 'FREE', 0);
