package com.mindcare.controller;

import com.mindcare.common.Result;
import com.mindcare.dto.StatisticsQueryDTO;
import com.mindcare.security.RequirePermission;
import com.mindcare.service.StatisticsService;
import com.mindcare.vo.StatisticsVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "数据统计")
@RestController
@RequestMapping("/statistics")
@RequiredArgsConstructor
public class StatisticsController {

    private final StatisticsService statisticsService;

    @Operation(summary = "预约与测评结果汇总分析")
    @GetMapping("/overview")
    @RequirePermission("statistics")
    public Result<StatisticsVO> overview(StatisticsQueryDTO query) {
        return Result.ok(statisticsService.overview(query));
    }
}
