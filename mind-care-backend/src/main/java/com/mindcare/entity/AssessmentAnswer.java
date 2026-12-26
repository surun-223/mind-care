package com.mindcare.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("assessment_answer")
public class AssessmentAnswer extends BaseEntity {
    private Long recordId;
    private Long questionId;
    private Integer questionNo;
    private Integer score;
}
