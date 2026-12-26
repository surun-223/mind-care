package com.mindcare.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class RiskNoticeVO {
    private Long id;
    private String content;
    private String riskHit;
    private Integer riskHandled;
    private LocalDateTime createTime;
}
