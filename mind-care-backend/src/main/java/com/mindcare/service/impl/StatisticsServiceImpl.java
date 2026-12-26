package com.mindcare.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.mindcare.dto.StatisticsQueryDTO;
import com.mindcare.entity.Article;
import com.mindcare.entity.SysRole;
import com.mindcare.entity.SysUserRole;
import com.mindcare.mapper.AppointmentMapper;
import com.mindcare.mapper.ArticleMapper;
import com.mindcare.mapper.AssessmentReportMapper;
import com.mindcare.mapper.SysRoleMapper;
import com.mindcare.mapper.SysUserMapper;
import com.mindcare.mapper.SysUserRoleMapper;
import com.mindcare.service.StatisticsService;
import com.mindcare.vo.StatisticsVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class StatisticsServiceImpl implements StatisticsService {

    private final SysUserMapper userMapper;
    private final SysRoleMapper roleMapper;
    private final SysUserRoleMapper userRoleMapper;
    private final AppointmentMapper appointmentMapper;
    private final AssessmentReportMapper reportMapper;
    private final ArticleMapper articleMapper;

    @Override
    public StatisticsVO overview(StatisticsQueryDTO query) {
        LocalDateTime end = query.getEnd() == null ? LocalDateTime.now() : query.getEnd();
        LocalDateTime start = query.getStart() == null ? end.minusDays(30) : query.getStart();

        Map<String, Long> roleCounts = roleMapper.selectList(Wrappers.<SysRole>lambdaQuery()
                        .in(SysRole::getRoleCode, List.of("STUDENT", "COUNSELOR")))
                .stream().collect(Collectors.toMap(SysRole::getRoleCode, role ->
                        countUserByRole(role.getId()), (a, b) -> a));

        StatisticsVO vo = new StatisticsVO();
        vo.setTotalUsers(userMapper.selectCount(null));
        vo.setTotalStudents(roleCounts.getOrDefault("STUDENT", 0L));
        vo.setTotalCounselors(roleCounts.getOrDefault("COUNSELOR", 0L));
        vo.setTotalAppointments(appointmentMapper.selectCount(null));
        vo.setTotalReports(reportMapper.selectCount(null));
        vo.setTotalArticles(articleMapper.selectCount(Wrappers.<Article>lambdaQuery()
                .eq(Article::getStatus, "PUBLISHED")));

        vo.setAppointmentStatus(toCountMap(appointmentMapper.countByStatus(start, end), "status"));
        vo.setReportLevel(toCountMap(reportMapper.countByLevel(start, end), "level"));
        vo.setScaleSummary(reportMapper.summaryByScale(start, end));
        vo.setTopCounselors(appointmentMapper.topCounselors(start, end));
        return vo;
    }

    private Long countUserByRole(Long roleId) {
        Long count = userRoleMapper.selectCount(Wrappers.<SysUserRole>lambdaQuery()
                .eq(SysUserRole::getRoleId, roleId));
        return count == null ? 0L : count;
    }

    private Map<String, Object> toCountMap(List<Map<String, Object>> rows, String key) {
        return rows.stream().collect(Collectors.toMap(
                row -> String.valueOf(row.get(key)),
                row -> row.get("cnt"),
                (a, b) -> a));
    }
}
