package com.mindcare.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;
import java.util.List;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("sys_user")
public class SysUser extends BaseEntity {
    private String username;
    private String password;
    private String realName;
    private String phone;
    private String email;
    private String avatar;
    private Integer gender;
    /** 1启用 0禁用 2待认证 */
    private Integer status;
    /** 咨询师认证：0未认证 1待审核 2已认证 */
    private Integer certification;
    private LocalDateTime lastLoginTime;

    /** 非数据库字段：角色编码 / 权限点，用于用户管理接口返回 */
    @com.baomidou.mybatisplus.annotation.TableField(exist = false)
    private List<String> roles;
}
