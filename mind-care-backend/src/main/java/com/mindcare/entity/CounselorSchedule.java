package com.mindcare.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.Version;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDate;
import java.time.LocalTime;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("counselor_schedule")
public class CounselorSchedule extends BaseEntity {
    private Long counselorId;
    private LocalDate workDate;
    private LocalTime startTime;
    private LocalTime endTime;
    /** FREE / BOOKED / DISABLED */
    private String status;
    @Version
    private Integer version;
    private String remark;
}
