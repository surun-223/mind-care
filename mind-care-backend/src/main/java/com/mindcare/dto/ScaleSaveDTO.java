package com.mindcare.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.List;

@Data
public class ScaleSaveDTO {
    /** 为空表示新建 */
    private Long id;
    @NotBlank(message = "量表编码不能为空")
    private String scaleCode;
    @NotBlank(message = "量表名称不能为空")
    private String scaleName;
    private String description;
    private Integer status = 1;
    @Valid
    @NotEmpty(message = "至少添加一道题目")
    private List<QuestionDTO> questions;

    @Data
    public static class QuestionDTO {
        private Integer questionNo;
        @NotBlank(message = "题目内容不能为空")
        private String content;
        @NotBlank(message = "请填写题目所属因子")
        private String dimension;
    }
}
