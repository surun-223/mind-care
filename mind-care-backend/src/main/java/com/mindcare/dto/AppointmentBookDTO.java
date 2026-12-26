package com.mindcare.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class AppointmentBookDTO {
    @NotNull(message = "请选择预约时段")
    private Long scheduleId;
    private String reason;
}
