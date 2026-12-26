package com.mindcare.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class ReplySaveDTO {
    @NotNull(message = "倾诉 ID 不能为空")
    private Long confessionId;
    @NotBlank(message = "回复内容不能为空")
    private String content;
    private Integer isAnonymous = 1;
}
