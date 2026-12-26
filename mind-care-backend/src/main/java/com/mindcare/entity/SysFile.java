package com.mindcare.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("sys_file")
public class SysFile extends BaseEntity {
    private String originalName;
    private String objectName;
    private String filePath;
    private String url;
    private Long fileSize;
    private String mimeType;
    private String businessType;
    private Long uploaderId;
}
