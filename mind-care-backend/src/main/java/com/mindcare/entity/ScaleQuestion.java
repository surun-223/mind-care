package com.mindcare.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("scale_question")
public class ScaleQuestion extends BaseEntity {
    private Long scaleId;
    private Integer questionNo;
    private String content;
    /** 因子编码，如 SOM / OBS */
    private String dimension;
    private Integer optionType;
    /** JSON 选项 [{"label":"没有","score":1}, ...] */
    private String options;
    private Integer sort;
}
