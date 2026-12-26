package com.mindcare.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("assessment_scale")
public class AssessmentScale extends BaseEntity {
    private String scaleCode;
    private String scaleName;
    private String description;
    private Integer questionCount;
    /** JSON 计分规则 */
    private String scoringRule;
    /** JSON 因子题号与阈值 */
    private String dimensionRule;
    private Integer status;
}
