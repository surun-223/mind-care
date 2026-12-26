package com.mindcare.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class ConfessionSaveDTO {
    @NotBlank(message = "内容不能为空")
    @Size(max = 2000, message = "内容不能超过 2000 字")
    private String content;
    /** JSON 数组字符串，如 ["焦虑","失眠"] */
    private String moodTags;
}
