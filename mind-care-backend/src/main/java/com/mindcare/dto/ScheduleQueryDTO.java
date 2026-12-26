package com.mindcare.dto;

import lombok.Data;

import java.time.LocalDate;

@Data
public class ScheduleQueryDTO {
    private Long counselorId;
    private LocalDate startDate;
    private LocalDate endDate;
}
