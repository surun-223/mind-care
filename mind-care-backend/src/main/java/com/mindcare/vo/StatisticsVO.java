package com.mindcare.vo;

import lombok.Data;

import java.util.List;
import java.util.Map;

@Data
public class StatisticsVO {
    private Long totalUsers;
    private Long totalStudents;
    private Long totalCounselors;
    private Long totalAppointments;
    private Long totalReports;
    private Long totalArticles;
    /** 预约状态分布 {"PENDING":12,...} */
    private Map<String, Object> appointmentStatus;
    /** 测评等级分布 */
    private Map<String, Object> reportLevel;
    /** 各量表测评次数与均分 */
    private List<Map<String, Object>> scaleSummary;
    /** 完成咨询次数 TOP10 咨询师 */
    private List<Map<String, Object>> topCounselors;
}
