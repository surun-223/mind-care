package com.mindcare.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("appointment_review")
public class AppointmentReview extends BaseEntity {
    private Long appointmentId;
    private Long counselorId;
    private Long studentId;
    /** 1~5 星 */
    private Integer rating;
    private String content;
    /** 1 公开显示 */
    private Integer status;
}
