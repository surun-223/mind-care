package com.mindcare.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ScheduleVO {
    private Long id;
    private Long counselorId;
    private String counselorName;
    private LocalDate workDate;
    private LocalTime startTime;
    private LocalTime endTime;
    private String timeSlot;
    private String status;
}
