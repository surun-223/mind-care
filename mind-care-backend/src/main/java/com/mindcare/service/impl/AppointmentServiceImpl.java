package com.mindcare.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.mindcare.common.BusinessException;
import com.mindcare.common.PageResult;
import com.mindcare.common.ResultCode;
import com.mindcare.dto.AppointmentAuditDTO;
import com.mindcare.dto.AppointmentBookDTO;
import com.mindcare.dto.PageQuery;
import com.mindcare.dto.ReviewSaveDTO;
import com.mindcare.dto.ScheduleQueryDTO;
import com.mindcare.dto.ScheduleSaveDTO;
import com.mindcare.entity.Appointment;
import com.mindcare.entity.AppointmentReview;
import com.mindcare.entity.CounselorProfile;
import com.mindcare.entity.CounselorSchedule;
import com.mindcare.entity.SysRole;
import com.mindcare.entity.SysUser;
import com.mindcare.entity.SysUserRole;
import com.mindcare.mapper.AppointmentMapper;
import com.mindcare.mapper.AppointmentReviewMapper;
import com.mindcare.mapper.CounselorProfileMapper;
import com.mindcare.mapper.CounselorScheduleMapper;
import com.mindcare.mapper.SysRoleMapper;
import com.mindcare.mapper.SysUserMapper;
import com.mindcare.mapper.SysUserRoleMapper;
import com.mindcare.security.SecurityUser;
import com.mindcare.service.AppointmentService;
import com.mindcare.util.RedisUtil;
import com.mindcare.vo.AppointmentVO;
import com.mindcare.vo.CounselorVO;
import com.mindcare.vo.ReviewVO;
import com.mindcare.vo.ScheduleVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.Comparator;
import java.util.function.Function;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class AppointmentServiceImpl implements AppointmentService {

    private static final DateTimeFormatter SLOT_FMT = DateTimeFormatter.ofPattern("HH:mm");

    private final AppointmentMapper appointmentMapper;
    private final AppointmentReviewMapper reviewMapper;
    private final CounselorScheduleMapper scheduleMapper;
    private final CounselorProfileMapper profileMapper;
    private final SysUserMapper userMapper;
    private final SysRoleMapper roleMapper;
    private final SysUserRoleMapper userRoleMapper;
    private final RedisUtil redisUtil;

    @Override
    public List<CounselorVO> listCounselors() {
        SysRole role = roleMapper.selectOne(Wrappers.<SysRole>lambdaQuery().eq(SysRole::getRoleCode, "COUNSELOR"));
        if (role == null) {
            return List.of();
        }
        Set<Long> counselorIds = userRoleMapper.selectList(
                        Wrappers.<SysUserRole>lambdaQuery().eq(SysUserRole::getRoleId, role.getId()))
                .stream().map(SysUserRole::getUserId).collect(Collectors.toSet());
        if (counselorIds.isEmpty()) {
            return List.of();
        }
        // 只展示已认证、启用的咨询师；待认证注册用户不会出现在学生端
        List<SysUser> users = userMapper.selectBatchIds(counselorIds).stream()
                .filter(u -> u.getStatus() != null && u.getStatus() == 1
                        && u.getCertification() != null && u.getCertification() == 2)
                .toList();
        if (users.isEmpty()) {
            return List.of();
        }
        List<Long> userIds = users.stream().map(SysUser::getId).toList();
        Map<Long, CounselorProfile> profiles = profileMapper.selectList(
                        Wrappers.<CounselorProfile>lambdaQuery().in(CounselorProfile::getUserId, userIds))
                .stream().collect(Collectors.toMap(CounselorProfile::getUserId, Function.identity(), (a, b) -> a));
        Map<Long, Long> freeSlots = scheduleMapper.selectList(
                        Wrappers.<CounselorSchedule>lambdaQuery()
                                .in(CounselorSchedule::getCounselorId, userIds)
                                .eq(CounselorSchedule::getStatus, "FREE")
                                .between(CounselorSchedule::getWorkDate, LocalDate.now(), LocalDate.now().plusDays(30)))
                .stream().collect(Collectors.groupingBy(CounselorSchedule::getCounselorId, Collectors.counting()));
        List<AppointmentReview> reviews = reviewMapper.selectList(
                Wrappers.<AppointmentReview>lambdaQuery().eq(AppointmentReview::getStatus, 1));
        Map<Long, Double> avgRatings = reviews.stream().collect(Collectors.groupingBy(
                AppointmentReview::getCounselorId, Collectors.averagingInt(AppointmentReview::getRating)));
        Map<Long, Long> reviewCounts = reviews.stream().collect(Collectors.groupingBy(
                AppointmentReview::getCounselorId, Collectors.counting()));

        return users.stream().map(u -> {
            CounselorProfile p = profiles.get(u.getId());
            return new CounselorVO(u.getId(),
                    u.getRealName() == null ? u.getUsername() : u.getRealName(),
                    p == null ? null : p.getTitle(),
                    p == null ? null : p.getSpecialties(),
                    p == null ? null : p.getIntroduction(),
                    p == null ? null : p.getOffice(),
                    p == null ? null : p.getExperienceYears(),
                    freeSlots.getOrDefault(u.getId(), 0L).intValue(),
                    avgRatings.containsKey(u.getId())
                            ? Math.round(avgRatings.get(u.getId()) * 10) / 10.0 : null,
                    reviewCounts.getOrDefault(u.getId(), 0L).intValue());
        }).sorted(Comparator.comparing(CounselorVO::getFreeSlots, Comparator.reverseOrder())).toList();
    }

    @Override
    public List<ScheduleVO> listSchedules(ScheduleQueryDTO query) {
        LocalDate start = query.getStartDate() == null ? LocalDate.now() : query.getStartDate();
        LocalDate end = query.getEndDate() == null ? start.plusDays(30) : query.getEndDate();
        List<CounselorSchedule> schedules = scheduleMapper.selectList(
                Wrappers.<CounselorSchedule>lambdaQuery()
                        .eq(query.getCounselorId() != null, CounselorSchedule::getCounselorId, query.getCounselorId())
                        .between(CounselorSchedule::getWorkDate, start, end)
                        .eq(CounselorSchedule::getStatus, "FREE")
                        .orderByAsc(CounselorSchedule::getWorkDate, CounselorSchedule::getStartTime));

        Map<Long, String> names = userNames(schedules.stream().map(CounselorSchedule::getCounselorId).toList());
        return schedules.stream().map(s -> new ScheduleVO(
                s.getId(), s.getCounselorId(), names.get(s.getCounselorId()),
                s.getWorkDate(), s.getStartTime(), s.getEndTime(), slot(s), s.getStatus())).toList();
    }

    @Override
    public void saveSchedule(ScheduleSaveDTO dto) {
        Long counselorId = dto.getCounselorId() == null ? currentUserId() : dto.getCounselorId();
        if (dto.getWorkDate() == null || dto.getStartTime() == null || dto.getEndTime() == null
                || !dto.getStartTime().isBefore(dto.getEndTime())) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "时段不合法");
        }
        // 与同一天已有时段重叠则拒绝
        Long overlap = scheduleMapper.selectCount(Wrappers.<CounselorSchedule>lambdaQuery()
                .eq(CounselorSchedule::getCounselorId, counselorId)
                .eq(CounselorSchedule::getWorkDate, dto.getWorkDate())
                .lt(CounselorSchedule::getStartTime, dto.getEndTime())
                .gt(CounselorSchedule::getEndTime, dto.getStartTime()));
        if (overlap != null && overlap > 0) {
            throw new BusinessException(ResultCode.CONFLICT, "该时段与已有排班重叠");
        }
        CounselorSchedule schedule = new CounselorSchedule();
        schedule.setCounselorId(counselorId);
        schedule.setWorkDate(dto.getWorkDate());
        schedule.setStartTime(dto.getStartTime());
        schedule.setEndTime(dto.getEndTime());
        schedule.setStatus("FREE");
        schedule.setVersion(0);
        scheduleMapper.insert(schedule);
        redisUtil.delete(RedisUtil.Keys.SCHEDULE + counselorId);
    }

    @Override
    public void deleteSchedule(Long id) {
        CounselorSchedule schedule = scheduleMapper.selectById(id);
        if (schedule == null) {
            return;
        }
        if (!"FREE".equals(schedule.getStatus())) {
            throw new BusinessException(ResultCode.CONFLICT, "已预约时段不可删除，请先取消预约");
        }
        scheduleMapper.deleteById(id);
        redisUtil.delete(RedisUtil.Keys.SCHEDULE + schedule.getCounselorId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void saveReview(ReviewSaveDTO dto) {
        Appointment appointment = appointmentMapper.selectById(dto.getAppointmentId());
        if (appointment == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "预约不存在");
        }
        if (!"COMPLETED".equals(appointment.getStatus())) {
            throw new BusinessException(ResultCode.APPOINTMENT_STATE_INVALID, "仅已完成的预约可以评价");
        }
        SecurityUser user = currentUser();
        if (!appointment.getStudentId().equals(user.getUserId()) && !user.getRoles().contains("ADMIN")) {
            throw new BusinessException(ResultCode.NO_PERMISSION_OPERATE);
        }
        Long exists = reviewMapper.selectCount(Wrappers.<AppointmentReview>lambdaQuery()
                .eq(AppointmentReview::getAppointmentId, appointment.getId()));
        if (exists != null && exists > 0) {
            throw new BusinessException(ResultCode.CONFLICT, "该预约已评价");
        }
        AppointmentReview review = new AppointmentReview();
        review.setAppointmentId(appointment.getId());
        review.setCounselorId(appointment.getCounselorId());
        review.setStudentId(appointment.getStudentId());
        review.setRating(dto.getRating());
        review.setContent(dto.getContent());
        review.setStatus(1);
        reviewMapper.insert(review);
    }

    @Override
    public List<ReviewVO> reviews(Long counselorId) {
        if (counselorId == null) {
            return List.of();
        }
        return reviewMapper.selectList(Wrappers.<AppointmentReview>lambdaQuery()
                        .eq(AppointmentReview::getCounselorId, counselorId)
                        .eq(AppointmentReview::getStatus, 1)
                        .orderByDesc(AppointmentReview::getCreateTime))
                .stream()
                .map(r -> new ReviewVO(r.getId(), r.getRating(), r.getContent(),
                        "已完成咨询的学生", r.getCreateTime()))
                .toList();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long book(AppointmentBookDTO dto) {
        Long studentId = currentUserId();
        CounselorSchedule schedule = scheduleMapper.selectById(dto.getScheduleId());
        if (schedule == null || "DISABLED".equals(schedule.getStatus())) {
            throw new BusinessException(ResultCode.NOT_FOUND, "预约时段不存在");
        }
        if (!"FREE".equals(schedule.getStatus())) {
            throw new BusinessException(ResultCode.SCHEDULE_NOT_FREE);
        }
        LocalDateTime slotStart = LocalDateTime.of(schedule.getWorkDate(), schedule.getStartTime());
        if (slotStart.isBefore(LocalDateTime.now())) {
            throw new BusinessException(ResultCode.SCHEDULE_EXPIRED);
        }

        CounselorProfile profile = profileMapper.selectOne(Wrappers.<CounselorProfile>lambdaQuery()
                .eq(CounselorProfile::getUserId, schedule.getCounselorId()));
        int maxDaily = profile == null || profile.getMaxDaily() == null ? 8 : profile.getMaxDaily();
        Long bookedToday = appointmentMapper.selectCount(Wrappers.<Appointment>lambdaQuery()
                .eq(Appointment::getCounselorId, schedule.getCounselorId())
                .eq(Appointment::getAppointmentDate, schedule.getWorkDate())
                .in(Appointment::getStatus, List.of("PENDING", "CONFIRMED", "COMPLETED")));
        if (bookedToday != null && bookedToday >= maxDaily) {
            throw new BusinessException(ResultCode.CONFLICT, "该咨询师当日预约已满");
        }

        // 乐观锁抢时段：version 不匹配说明被别人抢走，直接失败，不产生超卖
        CounselorSchedule lock = new CounselorSchedule();
        lock.setId(schedule.getId());
        lock.setStatus("BOOKED");
        lock.setVersion(schedule.getVersion());
        int rows = scheduleMapper.updateById(lock);
        if (rows == 0) {
            throw new BusinessException(ResultCode.SCHEDULE_NOT_FREE);
        }

        Appointment appointment = new Appointment();
        appointment.setAppointmentNo("AP" + LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"))
                + UUID.randomUUID().toString().substring(0, 6).toUpperCase());
        appointment.setStudentId(studentId);
        appointment.setCounselorId(schedule.getCounselorId());
        appointment.setScheduleId(schedule.getId());
        appointment.setAppointmentDate(schedule.getWorkDate());
        appointment.setTimeSlot(slot(schedule));
        appointment.setReason(dto.getReason());
        appointment.setStatus("PENDING");
        appointmentMapper.insert(appointment);

        redisUtil.delete(RedisUtil.Keys.SCHEDULE + schedule.getCounselorId());
        return appointment.getId();
    }

    @Override
    public IPage<AppointmentVO> pageAppointments(PageQuery query) {
        SecurityUser user = currentUser();
        boolean admin = user.getRoles().contains("ADMIN");
        boolean counselor = user.getRoles().contains("COUNSELOR");
        IPage<Appointment> page = appointmentMapper.selectPage(
                new Page<>(query.getPage(), query.getSize()),
                Wrappers.<Appointment>lambdaQuery()
                        .eq(!admin && counselor, Appointment::getCounselorId, user.getUserId())
                        .eq(!admin && !counselor, Appointment::getStudentId, user.getUserId())
                        .eq(query.getStatus() != null, Appointment::getStatus, query.getStatus())
                        .orderByDesc(Appointment::getAppointmentDate, Appointment::getCreateTime));
        return page.convert(a -> toVO(a));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void audit(AppointmentAuditDTO dto) {
        Appointment appointment = appointmentMapper.selectById(dto.getId());
        if (appointment == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "预约不存在");
        }
        SecurityUser user = currentUser();
        boolean admin = user.getRoles().contains("ADMIN");
        boolean counselor = user.getRoles().contains("COUNSELOR");
        String action = dto.getAction().toUpperCase();

        switch (action) {
            case "CONFIRM", "REJECT", "COMPLETE" -> {
                if (!admin && !(counselor && appointment.getCounselorId().equals(user.getUserId()))) {
                    throw new BusinessException(ResultCode.NO_PERMISSION_OPERATE);
                }
                String expect = switch (action) {
                    case "CONFIRM", "REJECT" -> "PENDING";
                    default -> "CONFIRMED";
                };
                if (!expect.equals(appointment.getStatus())) {
                    throw new BusinessException(ResultCode.APPOINTMENT_STATE_INVALID);
                }
                Appointment update = new Appointment();
                update.setId(appointment.getId());
                update.setStatus(switch (action) {
                    case "CONFIRM" -> "CONFIRMED";
                    case "REJECT" -> "REJECTED";
                    default -> "COMPLETED";
                });
                if ("CONFIRM".equals(action)) {
                    update.setConfirmTime(LocalDateTime.now());
                }
                if ("COMPLETE".equals(action)) {
                    update.setCompleteTime(LocalDateTime.now());
                    update.setRemark(dto.getReason());
                }
                appointmentMapper.updateById(update);
                if ("REJECT".equals(action)) {
                    releaseSchedule(appointment.getScheduleId());
                }
            }
            case "CANCEL" -> {
                if (!admin && !appointment.getStudentId().equals(user.getUserId())) {
                    throw new BusinessException(ResultCode.NO_PERMISSION_OPERATE);
                }
                if (!List.of("PENDING", "CONFIRMED").contains(appointment.getStatus())) {
                    throw new BusinessException(ResultCode.APPOINTMENT_STATE_INVALID);
                }
                Appointment update = new Appointment();
                update.setId(appointment.getId());
                update.setStatus("CANCELLED");
                update.setCancelReason(dto.getReason());
                appointmentMapper.updateById(update);
                releaseSchedule(appointment.getScheduleId());
            }
            default -> throw new BusinessException(ResultCode.PARAM_ERROR, "不支持的操作");
        }
    }

    @Override
    public AppointmentVO detail(Long id) {
        Appointment appointment = appointmentMapper.selectById(id);
        if (appointment == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "预约不存在");
        }
        return toVO(appointment);
    }

    private void releaseSchedule(Long scheduleId) {
        CounselorSchedule schedule = scheduleMapper.selectById(scheduleId);
        if (schedule == null) {
            return;
        }
        CounselorSchedule update = new CounselorSchedule();
        update.setId(scheduleId);
        update.setStatus("FREE");
        update.setVersion(schedule.getVersion());
        scheduleMapper.updateById(update);
        redisUtil.delete(RedisUtil.Keys.SCHEDULE + schedule.getCounselorId());
    }

    private AppointmentVO toVO(Appointment a) {
        AppointmentVO vo = new AppointmentVO();
        org.springframework.beans.BeanUtils.copyProperties(a, vo);
        Map<Long, String> names = userNames(List.of(a.getStudentId(), a.getCounselorId()));
        vo.setStudentName(names.get(a.getStudentId()));
        vo.setCounselorName(names.get(a.getCounselorId()));
        return vo;
    }

    private Map<Long, String> userNames(List<Long> ids) {
        List<Long> distinct = ids.stream().filter(java.util.Objects::nonNull).distinct().toList();
        if (distinct.isEmpty()) {
            return Map.of();
        }
        return userMapper.selectBatchIds(distinct).stream()
                .collect(Collectors.toMap(SysUser::getId,
                        u -> u.getRealName() == null ? u.getUsername() : u.getRealName(),
                        (a, b) -> a));
    }

    private String slot(CounselorSchedule s) {
        return s.getStartTime().format(SLOT_FMT) + "-" + s.getEndTime().format(SLOT_FMT);
    }

    private SecurityUser currentUser() {
        var auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof SecurityUser user)) {
            throw new BusinessException(ResultCode.UNAUTHORIZED);
        }
        return user;
    }

    private Long currentUserId() {
        return currentUser().getUserId();
    }
}
