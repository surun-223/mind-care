package com.mindcare.vo;

import lombok.Data;

import java.util.List;

@Data
public class ScaleVO {
    private Long id;
    private String scaleCode;
    private String scaleName;
    private String description;
    private Integer questionCount;
    private List<QuestionVO> questions;

    @Data
    public static class QuestionVO {
        private Integer questionNo;
        private String content;
        private String dimension;
        private List<OptionVO> options;
    }

    @Data
    public static class OptionVO {
        private String label;
        private Integer score;
    }
}
