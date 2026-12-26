package com.mindcare.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class RiskConfessionVO {
    private Long id;
    private String anonymousNo;
    private String content;
    private String riskHit;
    private Integer riskHandled;
    private LocalDateTime createTime;
    /** 以下为干预用真实身份，仅咨询师/管理员可见 */
    private Long authorId;
    private String studentName;
    private String phone;
}
