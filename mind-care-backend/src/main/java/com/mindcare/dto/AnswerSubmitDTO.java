package com.mindcare.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

@Data
public class AnswerSubmitDTO {
    @NotNull(message = "量表 ID 不能为空")
    private Long scaleId;
    @Valid
    @NotEmpty(message = "答案不能为空")
    private List<AnswerItem> answers;
    private Integer durationSeconds = 0;

    @Data
    public static class AnswerItem {
        @NotNull(message = "题号不能为空")
        private Integer questionNo;
        @NotNull(message = "分值不能为空")
        private Integer score;
    }
}
