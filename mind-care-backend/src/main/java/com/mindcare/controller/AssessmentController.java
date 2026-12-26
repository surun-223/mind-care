package com.mindcare.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.mindcare.common.Result;
import com.mindcare.dto.AnswerSubmitDTO;
import com.mindcare.dto.PageQuery;
import com.mindcare.dto.ScaleSaveDTO;
import com.mindcare.entity.AssessmentReport;
import com.mindcare.entity.AssessmentScale;
import com.mindcare.security.RequirePermission;
import com.mindcare.service.AssessmentService;
import com.mindcare.vo.AssessmentAnswerVO;
import com.mindcare.vo.AssessmentResultVO;
import com.mindcare.vo.ScaleVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "心理测评")
@RestController
@RequestMapping("/assessment")
@RequiredArgsConstructor
public class AssessmentController {

    private final AssessmentService assessmentService;

    @Operation(summary = "量表列表")
    @GetMapping("/scales")
    public Result<List<AssessmentScale>> scales() {
        return Result.ok(assessmentService.listScales());
    }

    @Operation(summary = "量表详情（含题目与选项，Redis 缓存）")
    @GetMapping("/scale/{id}")
    public Result<ScaleVO> scale(@PathVariable Long id) {
        return Result.ok(assessmentService.getScale(id));
    }

    @Operation(summary = "在线作答并自动生成报告")
    @PostMapping("/submit")
    @RequirePermission("assessment:take")
    public Result<AssessmentResultVO> submit(@Valid @RequestBody AnswerSubmitDTO dto) {
        return Result.ok(assessmentService.submit(dto));
    }

    @Operation(summary = "我的测评记录")
    @GetMapping("/reports")
    public Result<IPage<AssessmentReport>> reports(PageQuery query) {
        return Result.ok(assessmentService.myReports(query));
    }

    @Operation(summary = "报告详情")
    @GetMapping("/report/{id}")
    public Result<AssessmentResultVO> report(@PathVariable Long id) {
        return Result.ok(assessmentService.reportDetail(id));
    }

    @Operation(summary = "下载测评报告（文本）")
    @GetMapping("/report/{id}/export")
    public Result<java.util.Map<String, String>> exportReport(@PathVariable Long id) {
        return Result.ok(assessmentService.exportReport(id));
    }

    @Operation(summary = "逐题作答明细（老师可查看学生选择）")
    @GetMapping("/answers/{recordId}")
    public Result<List<AssessmentAnswerVO>> answers(@PathVariable Long recordId) {
        return Result.ok(assessmentService.answers(recordId));
    }

    @Operation(summary = "新建或编辑量表（老师/管理员）")
    @PostMapping("/scale/save")
    @RequirePermission("assessment:manage")
    public Result<Void> saveScale(@Valid @RequestBody ScaleSaveDTO dto) {
        assessmentService.saveScale(dto);
        return Result.ok();
    }

    @Operation(summary = "启用/停用量表（老师/管理员）")
    @PostMapping("/scale/status/{id}")
    @RequirePermission("assessment:manage")
    public Result<Void> setScaleStatus(@PathVariable Long id, @RequestParam Integer status) {
        assessmentService.setScaleStatus(id, status);
        return Result.ok();
    }
}
