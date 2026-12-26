package com.mindcare.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("confession_reply")
public class ConfessionReply extends BaseEntity {
    private Long confessionId;
    private Long counselorId;
    private String content;
    private Integer isAnonymous;
    private Integer status;
}
