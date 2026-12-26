package com.mindcare.vo;

import com.mindcare.entity.Appointment;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
public class AppointmentVO extends Appointment {
    private String studentName;
    private String counselorName;
}
