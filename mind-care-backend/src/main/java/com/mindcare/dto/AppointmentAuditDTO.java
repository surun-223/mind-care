package com.mindcare.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class AppointmentAuditDTO {
    @NotNull(message = "预约 ID 不能为空")
    private Long id;
    /** CONFIRM / REJECT / COMPLETE / CANCEL */
    @NotBlank(message = "操作不能为空")
    private String action;
    private String reason;
}
