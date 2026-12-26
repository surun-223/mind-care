package com.mindcare.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mindcare.common.BusinessException;
import com.mindcare.common.ResultCode;
import com.mindcare.dto.AnswerSubmitDTO;
import com.mindcare.dto.PageQuery;
import com.mindcare.dto.ScaleSaveDTO;
import com.mindcare.entity.AssessmentAnswer;
import com.mindcare.entity.AssessmentRecord;
import com.mindcare.entity.AssessmentReport;
import com.mindcare.entity.AssessmentScale;
import com.mindcare.entity.ScaleQuestion;
import com.mindcare.entity.SysUser;
import com.mindcare.mapper.AssessmentAnswerMapper;
import com.mindcare.mapper.AssessmentRecordMapper;
import com.mindcare.mapper.AssessmentReportMapper;
import com.mindcare.mapper.AssessmentScaleMapper;
import com.mindcare.mapper.ScaleQuestionMapper;
import com.mindcare.mapper.SysUserMapper;
import com.mindcare.security.SecurityUser;
import com.mindcare.service.AssessmentService;
import com.mindcare.util.RedisUtil;
import com.mindcare.vo.AssessmentAnswerVO;
import com.mindcare.vo.AssessmentResultVO;
import com.mindcare.vo.ScaleVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class AssessmentServiceImpl implements AssessmentService {

    /** 新建题目统一使用标准 1~5 级评分；老师只需维护题干与因子 */
    private static final String DEFAULT_OPTIONS = "[{\"label\":\"没有\",\"score\":1},"
            + "{\"label\":\"很轻\",\"score\":2},{\"label\":\"中等\",\"score\":3},"
            + "{\"label\":\"偏重\",\"score\":4},{\"label\":\"严重\",\"score\":5}]";
    private static final String DEFAULT_SCORING =
            "{\"minScore\":1,\"maxScore\":5,\"total\":\"SUM\",\"levelByMean\":{\"NORMAL\":1,\"MILD\":2,\"MODERATE\":3,\"SEVERE\":4}}";
    private static final Map<String, String> DIMENSION_NAMES = Map.ofEntries(
            Map.entry("SOM", "躯体化"), Map.entry("OBS", "强迫症状"), Map.entry("INT", "人际关系敏感"),
            Map.entry("DEP", "抑郁"), Map.entry("ANX", "焦虑"), Map.entry("HOS", "敌对"),
            Map.entry("PHO", "恐怖"), Map.entry("PAR", "偏执"), Map.entry("PSY", "精神病性"),
            Map.entry("STRESS", "压力"), Map.entry("STUDY", "学业"), Map.entry("SOCIAL", "人际"),
            Map.entry("CAREER", "就业"));

    private final AssessmentScaleMapper scaleMapper;
    private final ScaleQuestionMapper questionMapper;
    private final AssessmentRecordMapper recordMapper;
    private final AssessmentAnswerMapper answerMapper;
    private final AssessmentReportMapper reportMapper;
    private final SysUserMapper userMapper;
    private final RedisUtil redisUtil;
    private final ObjectMapper objectMapper;

    @Override
    public List<AssessmentScale> listScales() {
        return scaleMapper.selectList(Wrappers.<AssessmentScale>lambdaQuery()
                .eq(AssessmentScale::getStatus, 1).orderByAsc(AssessmentScale::getId));
    }

    @Override
    public ScaleVO getScale(Long scaleId) {
        AssessmentScale scale = loadScale(scaleId);
        List<ScaleQuestion> questions = loadQuestions(scaleId);
        if (scale == null || questions.isEmpty()) {
            throw new BusinessException(ResultCode.SCALE_NOT_FOUND);
        }
        ScaleVO vo = new ScaleVO();
        vo.setId(scale.getId());
        vo.setScaleCode(scale.getScaleCode());
        vo.setScaleName(scale.getScaleName());
        vo.setDescription(scale.getDescription());
        vo.setQuestionCount(questions.size());
        vo.setQuestions(questions.stream().map(q -> {
            ScaleVO.QuestionVO qvo = new ScaleVO.QuestionVO();
            qvo.setQuestionNo(q.getQuestionNo());
            qvo.setContent(q.getContent());
            qvo.setDimension(q.getDimension());
            try {
                qvo.setOptions(objectMapper.readValue(q.getOptions(),
                        new TypeReference<List<ScaleVO.OptionVO>>() {}));
            } catch (Exception e) {
                qvo.setOptions(List.of());
            }
            return qvo;
        }).toList());
        return vo;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AssessmentResultVO submit(AnswerSubmitDTO dto) {
        AssessmentScale scale = loadScale(dto.getScaleId());
        if (scale == null || !Integer.valueOf(1).equals(scale.getStatus())) {
            throw new BusinessException(ResultCode.SCALE_NOT_FOUND);
        }
        List<ScaleQuestion> questions = loadQuestions(dto.getScaleId());
        if (questions.isEmpty()) {
            throw new BusinessException(ResultCode.SCALE_NOT_FOUND);
        }
        if (dto.getAnswers().size() != questions.size()) {
            throw new BusinessException(ResultCode.QUESTION_INCOMPLETE);
        }

        Map<Integer, ScaleQuestion> questionMap = questions.stream()
                .collect(Collectors.toMap(ScaleQuestion::getQuestionNo, Function.identity(), (a, b) -> a));
        Map<Integer, Integer> scores = new LinkedHashMap<>();
        for (AnswerSubmitDTO.AnswerItem item : dto.getAnswers()) {
            ScaleQuestion q = questionMap.get(item.getQuestionNo());
            if (q == null) {
                throw new BusinessException(ResultCode.PARAM_ERROR, "题号不存在: " + item.getQuestionNo());
            }
            int score = item.getScore();
            if (score < 1 || score > 5 || !validScore(q, score)) {
                throw new BusinessException(ResultCode.ANSWER_SCORE_INVALID);
            }
            scores.put(item.getQuestionNo(), score);
        }
        if (scores.size() != questions.size()) {
            throw new BusinessException(ResultCode.QUESTION_INCOMPLETE);
        }

        int totalScore = scores.values().stream().mapToInt(Integer::intValue).sum();

        // 因子均分 + 阳性因子计数：规则完全由量表 dimension_rule 驱动，新增量表无需改代码
        Map<String, Double> factorScores = new LinkedHashMap<>();
        List<String> positiveFactorNames = new ArrayList<>();
        double positiveThreshold = 2.0;
        try {
            JsonNode rule = objectMapper.readTree(scale.getDimensionRule());
            positiveThreshold = rule.path("positiveThreshold").asDouble(2.0);
            for (JsonNode dim : rule.path("dimensions")) {
                String code = dim.path("code").asText();
                String name = dim.path("name").asText(code);
                double avg = 0;
                int count = 0;
                for (JsonNode item : dim.path("items")) {
                    Integer s = scores.get(item.asInt());
                    if (s != null) {
                        avg += s;
                        count++;
                    }
                }
                double factorAvg = count == 0 ? 0.0
                        : BigDecimal.valueOf(avg / count).setScale(2, RoundingMode.HALF_UP).doubleValue();
                factorScores.put(code, factorAvg);
                if (factorAvg >= positiveThreshold) {
                    positiveFactorNames.add(name);
                }
            }
        } catch (Exception e) {
            log.warn("解析量表因子规则失败, scaleId={}", dto.getScaleId(), e);
        }
        final double threshold = positiveThreshold;
        long positiveItems = factorScores.values().stream().filter(v -> v >= threshold).count();

        double mean = (double) totalScore / questions.size();
        String level = resolveLevel(scale.getScoringRule(), mean);

        String dimensionJson;
        try {
            dimensionJson = objectMapper.writeValueAsString(factorScores);
        } catch (Exception e) {
            throw new BusinessException(ResultCode.SERVER_ERROR, "报告生成失败");
        }

        SecurityUser user = currentUser();
        AssessmentRecord record = new AssessmentRecord();
        record.setUserId(user.getUserId());
        record.setScaleId(dto.getScaleId());
        record.setTotalScore(totalScore);
        record.setDimensionScores(dimensionJson);
        record.setLevel(level);
        record.setDurationSeconds(dto.getDurationSeconds() == null ? 0 : dto.getDurationSeconds());
        record.setSubmitTime(LocalDateTime.now());
        recordMapper.insert(record);

        List<AssessmentAnswer> answerList = new ArrayList<>(scores.size());
        scores.forEach((no, score) -> {
            AssessmentAnswer a = new AssessmentAnswer();
            a.setRecordId(record.getId());
            a.setQuestionId(questionMap.get(no).getId());
            a.setQuestionNo(no);
            a.setScore(score);
            answerList.add(a);
        });
        answerList.forEach(answerMapper::insert);

        AssessmentReport report = new AssessmentReport();
        report.setReportNo("RP" + LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"))
                + UUID.randomUUID().toString().substring(0, 6).toUpperCase());
        report.setRecordId(record.getId());
        report.setUserId(user.getUserId());
        report.setScaleId(dto.getScaleId());
        report.setTotalScore(totalScore);
        report.setDimensionScores(dimensionJson);
        report.setLevel(level);
        report.setPositiveItems((int) positiveItems);
        report.setConclusion(conclusion(level, positiveFactorNames, (int) positiveItems));
        report.setSuggestion(suggestion(level));
        reportMapper.insert(report);

        return new AssessmentResultVO(record.getId(), report.getReportNo(), totalScore, factorScores,
                level, (int) positiveItems, report.getConclusion(), report.getSuggestion());
    }

    @Override
    public IPage<AssessmentReport> myReports(PageQuery query) {
        SecurityUser user = currentUser();
        boolean manager = user.getRoles().contains("ADMIN") || user.getRoles().contains("COUNSELOR");
        // 老师/管理员只查看需要关注的测评（非 NORMAL）：正常结果不推送给老师
        return reportMapper.selectPage(new Page<>(query.getPage(), query.getSize()),
                Wrappers.<AssessmentReport>lambdaQuery()
                        .eq(!manager, AssessmentReport::getUserId, user.getUserId())
                        .ne(manager, AssessmentReport::getLevel, "NORMAL")
                        .eq(query.getStatus() != null, AssessmentReport::getLevel, query.getStatus())
                        .orderByDesc(AssessmentReport::getCreateTime));
    }

    @Override
    public AssessmentResultVO reportDetail(Long reportId) {
        AssessmentReport report = reportMapper.selectById(reportId);
        if (report == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "报告不存在");
        }
        SecurityUser user = currentUser();
        boolean manager = user.getRoles().contains("ADMIN") || user.getRoles().contains("COUNSELOR");
        if (!manager && !report.getUserId().equals(user.getUserId())) {
            throw new BusinessException(ResultCode.NO_PERMISSION_OPERATE);
        }
        Map<String, Double> factors;
        try {
            factors = objectMapper.readValue(report.getDimensionScores(),
                    new TypeReference<Map<String, Double>>() {});
        } catch (Exception e) {
            factors = Map.of();
        }
        return new AssessmentResultVO(report.getRecordId(), report.getReportNo(), report.getTotalScore(),
                factors, report.getLevel(), report.getPositiveItems(),
                report.getConclusion(), report.getSuggestion());
    }

    @Override
    public List<AssessmentAnswerVO> answers(Long recordId) {
        AssessmentRecord record = recordMapper.selectById(recordId);
        if (record == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "测评记录不存在");
        }
        SecurityUser user = currentUser();
        boolean manager = user.getRoles().contains("ADMIN") || user.getRoles().contains("COUNSELOR");
        if (!manager && !record.getUserId().equals(user.getUserId())) {
            throw new BusinessException(ResultCode.NO_PERMISSION_OPERATE);
        }

        Map<Integer, Integer> scoreMap = answerMapper.selectList(
                        Wrappers.<AssessmentAnswer>lambdaQuery().eq(AssessmentAnswer::getRecordId, recordId))
                .stream().collect(Collectors.toMap(AssessmentAnswer::getQuestionNo,
                        AssessmentAnswer::getScore, (a, b) -> a));
        Map<Integer, ScaleQuestion> questionMap = questionMapper.selectList(
                        Wrappers.<ScaleQuestion>lambdaQuery().eq(ScaleQuestion::getScaleId, record.getScaleId()))
                .stream().collect(Collectors.toMap(ScaleQuestion::getQuestionNo,
                        Function.identity(), (a, b) -> a));

        return scoreMap.entrySet().stream()
                .sorted(Map.Entry.comparingByKey())
                .map(entry -> {
                    Integer no = entry.getKey();
                    Integer score = entry.getValue();
                    ScaleQuestion q = questionMap.get(no);
                    String label = String.valueOf(score);
                    if (q != null) {
                        try {
                            for (JsonNode option : objectMapper.readTree(q.getOptions())) {
                                if (option.path("score").asInt(-1) == score) {
                                    label = option.path("label").asText(label);
                                    break;
                                }
                            }
                        } catch (Exception ignored) {
                            // 选项解析失败时回退显示分值
                        }
                    }
                    return new AssessmentAnswerVO(no, q == null ? null : q.getContent(),
                            q == null ? null : q.getDimension(), label, score);
                }).toList();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void saveScale(ScaleSaveDTO dto) {
        Long duplicate = scaleMapper.selectCount(Wrappers.<AssessmentScale>lambdaQuery()
                .eq(AssessmentScale::getScaleCode, dto.getScaleCode())
                .ne(dto.getId() != null, AssessmentScale::getId, dto.getId()));
        if (duplicate != null && duplicate > 0) {
            throw new BusinessException(ResultCode.CONFLICT, "量表编码已存在");
        }
        AssessmentScale scale = dto.getId() == null ? new AssessmentScale() : scaleMapper.selectById(dto.getId());
        if (dto.getId() != null && scale == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "量表不存在");
        }

        // 按题目因子自动汇总 dimension_rule，老师无需手写 JSON 计分规则
        Map<String, List<Integer>> grouped = new LinkedHashMap<>();
        int autoNo = 1;
        for (ScaleSaveDTO.QuestionDTO q : dto.getQuestions()) {
            int no = q.getQuestionNo() == null ? autoNo++ : q.getQuestionNo();
            String code = q.getDimension().trim().toUpperCase(Locale.ROOT);
            grouped.computeIfAbsent(code, k -> new ArrayList<>()).add(no);
        }
        List<Map<String, Object>> dimensions = new ArrayList<>();
        grouped.forEach((code, items) -> {
            Map<String, Object> dim = new LinkedHashMap<>();
            dim.put("code", code);
            dim.put("name", DIMENSION_NAMES.getOrDefault(code, code));
            dim.put("items", items);
            dimensions.add(dim);
        });
        Map<String, Object> dimensionRule = new LinkedHashMap<>();
        dimensionRule.put("dimensions", dimensions);
        dimensionRule.put("positiveThreshold", 2);
        String dimensionJson;
        try {
            dimensionJson = objectMapper.writeValueAsString(dimensionRule);
        } catch (Exception e) {
            throw new BusinessException(ResultCode.SERVER_ERROR, "量表规则生成失败");
        }

        scale.setScaleCode(dto.getScaleCode().trim().toUpperCase(Locale.ROOT));
        scale.setScaleName(dto.getScaleName());
        scale.setDescription(dto.getDescription());
        scale.setQuestionCount(dto.getQuestions().size());
        scale.setScoringRule(DEFAULT_SCORING);
        scale.setDimensionRule(dimensionJson);
        scale.setStatus(dto.getStatus() == null ? 1 : dto.getStatus());
        if (scale.getId() == null) {
            scaleMapper.insert(scale);
        } else {
            scaleMapper.updateById(scale);
            questionMapper.delete(Wrappers.<ScaleQuestion>lambdaQuery()
                    .eq(ScaleQuestion::getScaleId, scale.getId()));
        }

        int autoNoForInsert = 1;
        for (ScaleSaveDTO.QuestionDTO q : dto.getQuestions()) {
            ScaleQuestion question = new ScaleQuestion();
            question.setScaleId(scale.getId());
            question.setQuestionNo(q.getQuestionNo() == null ? autoNoForInsert++ : q.getQuestionNo());
            question.setContent(q.getContent());
            question.setDimension(q.getDimension().trim().toUpperCase(Locale.ROOT));
            question.setOptionType(1);
            question.setOptions(DEFAULT_OPTIONS);
            question.setSort(question.getQuestionNo());
            questionMapper.insert(question);
        }
        clearScaleCache(scale.getId());
    }

    @Override
    public Map<String, String> exportReport(Long reportId) {
        AssessmentReport report = reportMapper.selectById(reportId);
        if (report == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "报告不存在");
        }
        SecurityUser user = currentUser();
        boolean manager = user.getRoles().contains("ADMIN") || user.getRoles().contains("COUNSELOR");
        if (!manager && !report.getUserId().equals(user.getUserId())) {
            throw new BusinessException(ResultCode.NO_PERMISSION_OPERATE);
        }
        AssessmentScale scale = scaleMapper.selectById(report.getScaleId());
        SysUser student = userMapper.selectById(report.getUserId());
        String factorText;
        try {
            Map<String, Double> factors = objectMapper.readValue(report.getDimensionScores(),
                    new TypeReference<Map<String, Double>>() {});
            StringBuilder sb = new StringBuilder();
            factors.forEach((k, v) -> sb.append("  ").append(DIMENSION_NAMES.getOrDefault(k, k))
                    .append("（").append(k).append("）：").append(v).append(" 分\n"));
            factorText = sb.length() == 0 ? "  无\n" : sb.toString();
        } catch (Exception e) {
            factorText = "  无\n";
        }
        String content = "心理健康测评报告\n"
                + "========================================\n"
                + "报告编号：" + report.getReportNo() + "\n"
                + "测评量表：" + (scale == null ? "—" : scale.getScaleName()) + "\n"
                + "测评学生：" + (student == null ? "—" : student.getRealName()) + "\n"
                + "生成时间：" + report.getCreateTime() + "\n"
                + "----------------------------------------\n"
                + "总分：" + report.getTotalScore() + "\n"
                + "等级：" + levelName(report.getLevel()) + "\n"
                + "阳性因子：" + report.getPositiveItems() + " 项\n"
                + "因子得分：\n" + factorText
                + "----------------------------------------\n"
                + "测评结论：" + report.getConclusion() + "\n"
                + "建议：" + report.getSuggestion() + "\n"
                + "========================================\n"
                + "本报告由心理健康管理系统自动生成，仅供筛查参考，不构成医学诊断。\n";
        String filename = "测评报告_" + report.getReportNo() + ".txt";
        return Map.of("filename", filename, "content", content);
    }

    private String levelName(String level) {
        return switch (level == null ? "" : level) {
            case "NORMAL" -> "正常";
            case "MILD" -> "轻度";
            case "MODERATE" -> "中度";
            case "SEVERE" -> "重度";
            default -> level;
        };
    }

    @Override
    public void setScaleStatus(Long id, Integer status) {
        AssessmentScale scale = scaleMapper.selectById(id);
        if (scale == null) {
            throw new BusinessException(ResultCode.SCALE_NOT_FOUND);
        }
        AssessmentScale update = new AssessmentScale();
        update.setId(id);
        update.setStatus(status == null ? 1 : status);
        scaleMapper.updateById(update);
        clearScaleCache(id);
    }

    private void clearScaleCache(Long scaleId) {
        redisUtil.delete(RedisUtil.Keys.SCALE + scaleId);
        redisUtil.delete(RedisUtil.Keys.SCALE_QUESTIONS + scaleId);
    }

    private AssessmentScale loadScale(Long scaleId) {
        String key = RedisUtil.Keys.SCALE + scaleId;
        AssessmentScale scale = redisUtil.get(key, AssessmentScale.class);
        if (scale == null) {
            scale = scaleMapper.selectById(scaleId);
            if (scale != null) {
                redisUtil.set(key, scale, Duration.ofHours(2));
            }
        }
        return scale;
    }

    private List<ScaleQuestion> loadQuestions(Long scaleId) {
        String key = RedisUtil.Keys.SCALE_QUESTIONS + scaleId;
        List<ScaleQuestion> questions = redisUtil.get(key, new TypeReference<List<ScaleQuestion>>() {});
        if (questions == null || questions.isEmpty()) {
            questions = questionMapper.selectList(Wrappers.<ScaleQuestion>lambdaQuery()
                    .eq(ScaleQuestion::getScaleId, scaleId)
                    .orderByAsc(ScaleQuestion::getSort, ScaleQuestion::getQuestionNo));
            if (!questions.isEmpty()) {
                redisUtil.set(key, questions, Duration.ofHours(2));
            }
        }
        return questions;
    }

    private boolean validScore(ScaleQuestion question, int score) {
        try {
            JsonNode options = objectMapper.readTree(question.getOptions());
            for (JsonNode option : options) {
                if (option.path("score").asInt(-1) == score) {
                    return true;
                }
            }
            return false;
        } catch (Exception e) {
            return score >= 1 && score <= 5;
        }
    }

    private String resolveLevel(String scoringRule, double mean) {
        try {
            JsonNode thresholds = objectMapper.readTree(scoringRule).path("levelByMean");
            if (mean >= thresholds.path("SEVERE").asInt(4)) return "SEVERE";
            if (mean >= thresholds.path("MODERATE").asInt(3)) return "MODERATE";
            if (mean >= thresholds.path("MILD").asInt(2)) return "MILD";
        } catch (Exception ignored) {
            // 规则缺失时走默认阈值
            if (mean >= 4) return "SEVERE";
            if (mean >= 3) return "MODERATE";
            if (mean >= 2) return "MILD";
        }
        return "NORMAL";
    }

    private String conclusion(String level, List<String> factorNames, int positiveItems) {
        String risk = switch (level) {
            case "SEVERE" -> "筛查结果提示存在较明显的心理困扰";
            case "MODERATE" -> "筛查结果提示存在中度心理困扰";
            case "MILD" -> "筛查结果提示存在轻度心理波动";
            default -> "筛查结果总体处于正常范围";
        };
        String factors = factorNames.isEmpty() ? "" : "，建议重点关注：" + String.join("、", factorNames);
        return risk + "，阳性因子 " + positiveItems + " 项" + factors + "。本结果仅供筛查参考，不构成医学诊断。";
    }

    private String suggestion(String level) {
        return switch (level) {
            case "SEVERE" -> "建议尽快预约心理咨询师进行面对面评估，同时告知可信赖的家人或朋友，避免独自承受。";
            case "MODERATE" -> "建议预约一次心理咨询，规律作息并保持每周 3 次以上有氧运动，两周后复测。";
            case "MILD" -> "可先通过规律睡眠、正念呼吸和社交支持进行自我调节，若持续两周未缓解请预约咨询。";
            default -> "继续保持良好作息与运动习惯，可按学期定期复测以跟踪心理状态变化。";
        };
    }

    private SecurityUser currentUser() {
        var auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof SecurityUser user)) {
            throw new BusinessException(ResultCode.UNAUTHORIZED);
        }
        return user;
    }
}
