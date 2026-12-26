package com.mindcare.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CounselorVO {
    private Long userId;
    private String name;
    private String title;
    private String specialties;
    private String introduction;
    private String office;
    private Integer experienceYears;
    /** 当前可预约空闲时段数 */
    private Integer freeSlots;
    /** 学生评价平均分（保留 1 位小数） */
    private Double rating;
    /** 评价数量 */
    private Integer reviewCount;
}
