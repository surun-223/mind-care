package com.mindcare.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class AssessmentResultVO {
    private Long recordId;
    private String reportNo;
    private Integer totalScore;
    private Map<String, Double> dimensionScores;
    private String level;
    private Integer positiveItems;
    private String conclusion;
    private String suggestion;
}
