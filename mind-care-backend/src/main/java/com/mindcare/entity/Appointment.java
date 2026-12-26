package com.mindcare.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("appointment")
public class Appointment extends BaseEntity {
    private String appointmentNo;
    private Long studentId;
    private Long counselorId;
    private Long scheduleId;
    private LocalDate appointmentDate;
    private String timeSlot;
    private String reason;
    /** PENDING / CONFIRMED / COMPLETED / CANCELLED / REJECTED */
    private String status;
    private String cancelReason;
    private LocalDateTime confirmTime;
    private LocalDateTime completeTime;
    private String remark;
}
