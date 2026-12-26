package com.mindcare.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("assessment_record")
public class AssessmentRecord extends BaseEntity {
    private Long userId;
    private Long scaleId;
    private Integer totalScore;
    /** JSON 因子均分 */
    private String dimensionScores;
    /** NORMAL / MILD / MODERATE / SEVERE */
    private String level;
    private Integer durationSeconds;
    private LocalDateTime submitTime;
}
