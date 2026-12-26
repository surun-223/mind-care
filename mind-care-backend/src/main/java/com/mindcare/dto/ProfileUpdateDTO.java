package com.mindcare.dto;

import jakarta.validation.constraints.Pattern;
import lombok.Data;

@Data
public class ProfileUpdateDTO {
    private String realName;
    @Pattern(regexp = "^1[3-9]\\d{9}$", message = "手机号格式错误")
    private String phone;
    private String email;
    private String avatar;
}
