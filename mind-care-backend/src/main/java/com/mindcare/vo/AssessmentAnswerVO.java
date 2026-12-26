package com.mindcare.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class AssessmentAnswerVO {
    private Integer questionNo;
    private String content;
    private String dimension;
    private String selectedLabel;
    private Integer score;
}
