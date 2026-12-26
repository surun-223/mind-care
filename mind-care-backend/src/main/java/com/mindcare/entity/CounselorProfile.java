package com.mindcare.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("counselor_profile")
public class CounselorProfile extends BaseEntity {
    private Long userId;
    private String title;
    private String specialties;
    private String introduction;
    private String office;
    private Integer experienceYears;
    private Integer maxDaily;
    /** 1接单 0停诊 */
    private Integer status;
}
