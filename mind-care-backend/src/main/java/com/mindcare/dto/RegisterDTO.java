package com.mindcare.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class RegisterDTO {
    @NotBlank(message = "账号不能为空")
    private String username;
    @NotBlank(message = "密码不能为空")
    @Size(min = 6, message = "密码至少 6 位")
    private String password;
    /** 实名信息：用于身份核验，咨询师需管理员审核通过后才可接单 */
    @NotBlank(message = "真实姓名不能为空")
    private String realName;
    @NotBlank(message = "手机号不能为空")
    @Pattern(regexp = "^1[3-9]\\d{9}$", message = "手机号格式错误")
    private String phone;
    private String email;
    /** STUDENT / COUNSELOR / ADMIN；咨询师注册后进入待认证状态 */
    @NotBlank(message = "角色不能为空")
    private String roleCode;
    /** 注册 ADMIN 时必填：超级管理员设置的邀请码 */
    private String inviteCode;
}
