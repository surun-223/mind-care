package com.mindcare.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.mindcare.common.Result;
import com.mindcare.dto.ConfessionSaveDTO;
import com.mindcare.dto.PageQuery;
import com.mindcare.dto.ReplySaveDTO;
import com.mindcare.security.RequirePermission;
import com.mindcare.service.ConfessionService;
import com.mindcare.vo.ConfessionVO;
import com.mindcare.vo.RiskConfessionVO;
import com.mindcare.vo.RiskNoticeVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "匿名倾诉")
@RestController
@RequestMapping("/confession")
@RequiredArgsConstructor
public class ConfessionController {

    private final ConfessionService confessionService;

    @Operation(summary = "匿名发布困扰")
    @PostMapping("/publish")
    public Result<Long> publish(@Valid @RequestBody ConfessionSaveDTO dto) {
        return Result.ok(confessionService.publish(dto));
    }

    @Operation(summary = "树洞列表")
    @GetMapping("/list")
    public Result<IPage<ConfessionVO>> list(PageQuery query) {
        return Result.ok(confessionService.list(query));
    }

    @Operation(summary = "树洞详情（不返回作者 ID）")
    @GetMapping("/{id}")
    public Result<ConfessionVO> detail(@PathVariable Long id) {
        return Result.ok(confessionService.detail(id));
    }

    @Operation(summary = "作者删除自己的倾诉（管理员可删除违规内容）")
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        confessionService.delete(id);
        return Result.ok();
    }

    @Operation(summary = "咨询师回复")
    @PostMapping("/reply")
    @RequirePermission("confession:reply")
    public Result<Void> reply(@Valid @RequestBody ReplySaveDTO dto) {
        confessionService.reply(dto);
        return Result.ok();
    }

    @Operation(summary = "隐藏不当内容")
    @PostMapping("/hide/{id}")
    @RequirePermission("confession:reply")
    public Result<Void> hide(@PathVariable Long id) {
        confessionService.hide(id);
        return Result.ok();
    }

    @Operation(summary = "我发布的风险倾诉（登录后关怀提醒用）")
    @GetMapping("/my-risk")
    public Result<List<RiskNoticeVO>> myRisks() {
        return Result.ok(confessionService.myRisks());
    }

    @Operation(summary = "风险预警列表（仅咨询师/管理员，含回溯身份）")
    @GetMapping("/risks")
    @RequirePermission("confession:reply")
    public Result<List<RiskConfessionVO>> risks() {
        return Result.ok(confessionService.risks());
    }

    @Operation(summary = "标记风险倾诉已介入处理")
    @PostMapping("/risk/{id}/handle")
    @RequirePermission("confession:reply")
    public Result<Void> handleRisk(@PathVariable Long id) {
        confessionService.handleRisk(id);
        return Result.ok();
    }
}
