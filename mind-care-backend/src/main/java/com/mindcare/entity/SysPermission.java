package com.mindcare.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("sys_permission")
public class SysPermission extends BaseEntity {
    private Long parentId;
    private String permissionCode;
    private String permissionName;
    /** 1目录 2菜单 3按钮/接口 */
    private Integer type;
    private String path;
    private String component;
    private String icon;
    private Integer sort;
    private Integer status;
}
