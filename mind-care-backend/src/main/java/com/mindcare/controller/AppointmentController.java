package com.mindcare.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.mindcare.common.Result;
import com.mindcare.dto.AppointmentAuditDTO;
import com.mindcare.dto.AppointmentBookDTO;
import com.mindcare.dto.PageQuery;
import com.mindcare.dto.ReviewSaveDTO;
import com.mindcare.dto.ScheduleQueryDTO;
import com.mindcare.dto.ScheduleSaveDTO;
import com.mindcare.security.RequirePermission;
import com.mindcare.service.AppointmentService;
import com.mindcare.vo.AppointmentVO;
import com.mindcare.vo.CounselorVO;
import com.mindcare.vo.ReviewVO;
import com.mindcare.vo.ScheduleVO;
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

@Tag(name = "预约咨询")
@RestController
@RequestMapping("/appointment")
@RequiredArgsConstructor
public class AppointmentController {

    private final AppointmentService appointmentService;

    @Operation(summary = "已认证咨询师列表（含擅长方向与可预约时段数）")
    @GetMapping("/counselors")
    public Result<List<CounselorVO>> counselors() {
        return Result.ok(appointmentService.listCounselors());
    }

    @Operation(summary = "查看咨询师空闲时段")
    @GetMapping("/schedules")
    public Result<List<ScheduleVO>> schedules(ScheduleQueryDTO query) {
        return Result.ok(appointmentService.listSchedules(query));
    }

    @Operation(summary = "新增排班（咨询师/管理员）")
    @PostMapping("/schedule")
    public Result<Void> saveSchedule(@Valid @RequestBody ScheduleSaveDTO dto) {
        appointmentService.saveSchedule(dto);
        return Result.ok();
    }

    @Operation(summary = "删除空闲排班")
    @DeleteMapping("/schedule/{id}")
    public Result<Void> deleteSchedule(@PathVariable Long id) {
        appointmentService.deleteSchedule(id);
        return Result.ok();
    }

    @Operation(summary = "在线预约（乐观锁抢时段）")
    @PostMapping("/book")
    @RequirePermission("appointment:book")
    public Result<Long> book(@Valid @RequestBody AppointmentBookDTO dto) {
        return Result.ok(appointmentService.book(dto));
    }

    @Operation(summary = "预约列表：学生看自己 / 咨询师看自己 / 管理员看全部")
    @GetMapping("/page")
    public Result<IPage<AppointmentVO>> page(PageQuery query) {
        return Result.ok(appointmentService.pageAppointments(query));
    }

    @Operation(summary = "状态流转：CONFIRM/REJECT/COMPLETE/CANCEL（Service 内按角色与归属校验）")
    @PostMapping("/audit")
    public Result<Void> audit(@Valid @RequestBody AppointmentAuditDTO dto) {
        appointmentService.audit(dto);
        return Result.ok();
    }

    @Operation(summary = "预约详情")
    @GetMapping("/{id}")
    public Result<AppointmentVO> detail(@PathVariable Long id) {
        return Result.ok(appointmentService.detail(id));
    }

    @Operation(summary = "为已完成的预约打分评价")
    @PostMapping("/review")
    public Result<Void> saveReview(@Valid @RequestBody ReviewSaveDTO dto) {
        appointmentService.saveReview(dto);
        return Result.ok();
    }

    @Operation(summary = "咨询师公开评价列表，供其他学生参考")
    @GetMapping("/reviews/{counselorId}")
    public Result<List<ReviewVO>> reviews(@PathVariable Long counselorId) {
        return Result.ok(appointmentService.reviews(counselorId));
    }
}
