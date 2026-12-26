package com.mindcare.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.mindcare.dto.PageQuery;
import com.mindcare.dto.UserUpdateDTO;
import com.mindcare.entity.SysPermission;
import com.mindcare.entity.SysUser;

import java.util.List;

public interface UserManageService {
    IPage<SysUser> page(PageQuery query);

    void update(UserUpdateDTO dto);

    void delete(Long id);

    void certify(Long id, Integer certification);

    List<SysPermission> allPermissions();

    /** 获取管理员注册邀请码（仅超级管理员） */
    String getAdminCode();

    /** 修改管理员注册邀请码（仅超级管理员） */
    void updateAdminCode(String code);
}
