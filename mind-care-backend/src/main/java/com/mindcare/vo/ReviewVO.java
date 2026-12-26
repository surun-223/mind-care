package com.mindcare.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ReviewVO {
    private Long id;
    private Integer rating;
    private String content;
    /** 公开评价统一显示「已完成咨询的学生」，不暴露真实身份 */
    private String studentName;
    private LocalDateTime createTime;
}
