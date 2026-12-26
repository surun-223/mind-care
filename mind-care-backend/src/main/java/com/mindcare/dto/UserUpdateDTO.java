package com.mindcare.dto;

import lombok.Data;

import java.util.List;

@Data
public class UserUpdateDTO {
    private Long id;
    private String realName;
    private String phone;
    private String email;
    private String avatar;
    /** 1启用 0禁用 2待认证 */
    private Integer status;
    /** 咨询师认证：0未认证 1待审核 2已认证 */
    private Integer certification;
    private List<String> roleCodes;
}
