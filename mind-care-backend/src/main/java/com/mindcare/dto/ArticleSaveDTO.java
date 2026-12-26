package com.mindcare.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class ArticleSaveDTO {
    private Long id;
    @NotNull(message = "分类不能为空")
    private Long categoryId;
    @NotBlank(message = "标题不能为空")
    private String title;
    private String summary;
    @NotBlank(message = "正文不能为空")
    private String content;
    private String coverImage;
    private String source;
    /** DRAFT / PUBLISHED / OFFLINE */
    private String status;
    private Integer isTop = 0;
}
