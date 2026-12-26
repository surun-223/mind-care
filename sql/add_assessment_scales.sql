-- 追加量表管理权限 + 3 套新量表（SAS / SDS / 大学生压力量表）
USE mind_care;

INSERT INTO sys_permission (id, parent_id, permission_code, permission_name, type, path, component, icon, sort) VALUES
(60, 20, 'assessment:manage', '管理量表', 3, NULL, NULL, NULL, 22)
ON DUPLICATE KEY UPDATE permission_name = '管理量表', status = 1;

INSERT INTO sys_role_permission (role_id, permission_id) VALUES (2,60),(3,60)
ON DUPLICATE KEY UPDATE role_id = role_id;

SET @opts = '[{"label":"没有","score":1},{"label":"很轻","score":2},{"label":"中等","score":3},{"label":"偏重","score":4},{"label":"严重","score":5}]';
SET @scoring = '{"minScore":1,"maxScore":5,"total":"SUM","levelByMean":{"NORMAL":1,"MILD":2,"MODERATE":3,"SEVERE":4}}';

INSERT INTO assessment_scale (id, scale_code, scale_name, description, question_count, scoring_rule, dimension_rule, status) VALUES
(2, 'SAS', '焦虑自评量表 SAS', 'Zung 焦虑自评量表，20 个条目测评焦虑状态（示例 10 题）。', 10,
 @scoring, '{"dimensions":[{"code":"ANX","name":"焦虑","items":[1,2,3,4,5,6,7,8,9,10]}],"positiveThreshold":2}', 1),
(3, 'SDS', '抑郁自评量表 SDS', 'Zung 抑郁自评量表，用于抑郁情绪筛查（示例 10 题）。', 10,
 @scoring, '{"dimensions":[{"code":"DEP","name":"抑郁","items":[1,2,3,4,5,6,7,8,9,10]}],"positiveThreshold":2}', 1),
(4, 'STRESS', '大学生压力量表', '评估学业、人际、就业与生活压力来源。', 9,
 @scoring, '{"dimensions":[{"code":"STRESS","name":"压力","items":[1,2,3]},{"code":"STUDY","name":"学业","items":[4,5,6]},{"code":"SOCIAL","name":"人际","items":[7,8]},{"code":"CAREER","name":"就业","items":[9]}],"positiveThreshold":2}', 1)
ON DUPLICATE KEY UPDATE scale_name = VALUES(scale_name), question_count = VALUES(question_count),
  scoring_rule = VALUES(scoring_rule), dimension_rule = VALUES(dimension_rule), status = 1;

-- SAS
INSERT INTO scale_question (scale_id, question_no, content, dimension, option_type, options, sort) VALUES
(2,1,'我觉得比平常容易紧张和着急','ANX',1,@opts,1),
(2,2,'我无缘无故地感到害怕','ANX',1,@opts,2),
(2,3,'我容易心里烦乱或觉得惊恐','ANX',1,@opts,3),
(2,4,'我觉得我可能将要发疯','ANX',1,@opts,4),
(2,5,'我觉得一切都很好，也不会发生什么不幸','ANX',1,@opts,5),
(2,6,'我手脚发抖打颤','ANX',1,@opts,6),
(2,7,'我因为头痛、颈痛和背痛而苦恼','ANX',1,@opts,7),
(2,8,'我感觉容易衰弱和疲乏','ANX',1,@opts,8),
(2,9,'我觉得心平气和，并且容易安静坐着','ANX',1,@opts,9),
(2,10,'我因为一阵阵头晕而苦恼','ANX',1,@opts,10);

-- SDS
INSERT INTO scale_question (scale_id, question_no, content, dimension, option_type, options, sort) VALUES
(3,1,'我感到情绪沮丧，郁闷','DEP',1,@opts,1),
(3,2,'我感到早晨心情最好','DEP',1,@opts,2),
(3,3,'我要哭或想哭','DEP',1,@opts,3),
(3,4,'我夜间睡眠不好','DEP',1,@opts,4),
(3,5,'我吃饭像平时一样多','DEP',1,@opts,5),
(3,6,'我的心跳比平时快','DEP',1,@opts,6),
(3,7,'我感到疲乏无力','DEP',1,@opts,7),
(3,8,'我的头脑像往常一样清楚','DEP',1,@opts,8),
(3,9,'我觉得生活空虚','DEP',1,@opts,9),
(3,10,'我总是感到闷闷不乐','DEP',1,@opts,10);

-- 大学生压力量表
INSERT INTO scale_question (scale_id, question_no, content, dimension, option_type, options, sort) VALUES
(4,1,'最近我感到整体压力很大','STRESS',1,@opts,1),
(4,2,'我担心的事情比平时多','STRESS',1,@opts,2),
(4,3,'我很难放松下来','STRESS',1,@opts,3),
(4,4,'考试或学业成绩让我焦虑','STUDY',1,@opts,4),
(4,5,'我觉得学习任务难以完成','STUDY',1,@opts,5),
(4,6,'我对专业发展感到迷茫','STUDY',1,@opts,6),
(4,7,'与同学或室友相处让我感到消耗','SOCIAL',1,@opts,7),
(4,8,'我担心别人对我的评价','SOCIAL',1,@opts,8),
(4,9,'就业前景让我感到压力','CAREER',1,@opts,9);
