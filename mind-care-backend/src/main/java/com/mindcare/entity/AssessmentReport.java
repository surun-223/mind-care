package com.mindcare.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("assessment_report")
public class AssessmentReport extends BaseEntity {
    private String reportNo;
    private Long recordId;
    private Long userId;
    private Long scaleId;
    private Integer totalScore;
    private String dimensionScores;
    private String level;
    private Integer positiveItems;
    private String conclusion;
    private String suggestion;
}
