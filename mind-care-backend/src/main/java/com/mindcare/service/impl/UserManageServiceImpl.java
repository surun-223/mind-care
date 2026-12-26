package com.mindcare.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.mindcare.security.SecurityUser;
import org.springframework.security.core.context.SecurityContextHolder;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.mindcare.common.BusinessException;
import com.mindcare.common.ResultCode;
import com.mindcare.dto.PageQuery;
import com.mindcare.dto.UserUpdateDTO;
import com.mindcare.entity.SysConfig;
import com.mindcare.entity.SysPermission;
import com.mindcare.entity.SysRole;
import com.mindcare.entity.SysUser;
import com.mindcare.entity.SysUserRole;
import com.mindcare.mapper.SysConfigMapper;
import com.mindcare.mapper.SysPermissionMapper;
import com.mindcare.mapper.SysRoleMapper;
import com.mindcare.mapper.SysUserMapper;
import com.mindcare.mapper.SysUserRoleMapper;
import com.mindcare.security.CustomUserDetailsService;
import com.mindcare.service.UserManageService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class UserManageServiceImpl implements UserManageService {

    private final SysUserMapper userMapper;
    private final SysRoleMapper roleMapper;
    private final SysUserRoleMapper userRoleMapper;
    private final SysPermissionMapper permissionMapper;
    private final SysConfigMapper configMapper;
    private final CustomUserDetailsService userDetailsService;

    @Override
    public IPage<SysUser> page(PageQuery query) {
        IPage<SysUser> page = userMapper.selectPage(
                new Page<>(query.getPage(), query.getSize()),
                Wrappers.<SysUser>lambdaQuery()
                        .and(query.getKeyword() != null, w -> w
                                .like(SysUser::getRealName, query.getKeyword())
                                .or().like(SysUser::getUsername, query.getKeyword()))
                        .eq(query.getStatus() != null, SysUser::getStatus, query.getStatus())
                        .eq(query.getCertification() != null, SysUser::getCertification, query.getCertification())
                        .orderByDesc(SysUser::getCreateTime));
        page.getRecords().forEach(user -> user.setRoles(loadRoleCodes(user.getId())));
        return page;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void update(UserUpdateDTO dto) {
        SysUser user = userMapper.selectById(dto.getId());
        if (user == null) {
            throw new BusinessException(ResultCode.USER_NOT_EXIST);
        }
        guardManage(dto.getId());
        // 只有超级管理员能授予或剥夺 SUPER_ADMIN 角色
        if (dto.getRoleCodes() != null && dto.getRoleCodes().contains("SUPER_ADMIN")
                && !currentUser().getRoles().contains("SUPER_ADMIN")) {
            throw new BusinessException(ResultCode.NO_PERMISSION_OPERATE, "只有超级管理员能授予超级管理员角色");
        }
        SysUser update = new SysUser();
        update.setId(dto.getId());
        update.setRealName(dto.getRealName());
        update.setPhone(dto.getPhone());
        update.setEmail(dto.getEmail());
        update.setAvatar(dto.getAvatar());
        update.setStatus(dto.getStatus());
        update.setCertification(dto.getCertification());
        userMapper.updateById(update);

        if (dto.getRoleCodes() != null && !dto.getRoleCodes().isEmpty()) {
            List<SysRole> roles = roleMapper.selectList(Wrappers.<SysRole>lambdaQuery()
                    .in(SysRole::getRoleCode, dto.getRoleCodes()));
            userRoleMapper.delete(Wrappers.<SysUserRole>lambdaQuery().eq(SysUserRole::getUserId, dto.getId()));
            roles.forEach(role -> {
                SysUserRole ur = new SysUserRole();
                ur.setUserId(dto.getId());
                ur.setRoleId(role.getId());
                userRoleMapper.insert(ur);
            });
        }
        userDetailsService.clearPermissionCache(user.getUsername());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        SysUser user = userMapper.selectById(id);
        if (user == null) {
            return;
        }
        guardManage(id);
        userMapper.deleteById(id);
        userRoleMapper.delete(Wrappers.<SysUserRole>lambdaQuery().eq(SysUserRole::getUserId, id));
        userDetailsService.clearPermissionCache(user.getUsername());
    }

    @Override
    public void certify(Long id, Integer certification) {
        SysUser update = new SysUser();
        update.setId(id);
        update.setCertification(certification);
        userMapper.updateById(update);
        SysUser user = userMapper.selectById(id);
        if (user != null) {
            userDetailsService.clearPermissionCache(user.getUsername());
        }
    }

    @Override
    public List<SysPermission> allPermissions() {
        return permissionMapper.selectList(Wrappers.<SysPermission>lambdaQuery()
                .eq(SysPermission::getStatus, 1).orderByAsc(SysPermission::getSort));
    }

    @Override
    public String getAdminCode() {
        requireSuperAdmin();
        SysConfig cfg = configMapper.selectOne(Wrappers.<SysConfig>lambdaQuery()
                .eq(SysConfig::getConfigKey, "admin_register_code"));
        return cfg == null ? null : cfg.getConfigValue();
    }

    @Override
    public void updateAdminCode(String code) {
        requireSuperAdmin();
        if (code == null || code.isBlank()) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "邀请码不能为空");
        }
        SysConfig cfg = configMapper.selectOne(Wrappers.<SysConfig>lambdaQuery()
                .eq(SysConfig::getConfigKey, "admin_register_code"));
        if (cfg == null) {
            cfg = new SysConfig();
            cfg.setConfigKey("admin_register_code");
            cfg.setConfigValue(code);
            cfg.setRemark("管理员注册邀请码，仅超级管理员可查看与修改");
            configMapper.insert(cfg);
        } else {
            SysConfig update = new SysConfig();
            update.setId(cfg.getId());
            update.setConfigValue(code);
            configMapper.updateById(update);
        }
    }

    private void requireSuperAdmin() {
        SecurityUser user = currentUser();
        if (!user.getRoles().contains("SUPER_ADMIN")) {
            throw new BusinessException(ResultCode.FORBIDDEN, "仅超级管理员可操作");
        }
    }

    /** 当前登录用户主体 */
    private SecurityUser currentUser() {
        var auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof SecurityUser user)) {
            throw new BusinessException(ResultCode.UNAUTHORIZED);
        }
        return user;
    }

    /** 指定用户是否拥有 SUPER_ADMIN 角色 */
    private boolean isSuperAdmin(Long userId) {
        List<Long> roleIds = userRoleMapper.selectList(
                        Wrappers.<SysUserRole>lambdaQuery().eq(SysUserRole::getUserId, userId))
                .stream().map(SysUserRole::getRoleId).toList();
        if (roleIds.isEmpty()) return false;
        return roleMapper.selectCount(Wrappers.<SysRole>lambdaQuery()
                .in(SysRole::getId, roleIds).eq(SysRole::getRoleCode, "SUPER_ADMIN")) > 0;
    }

    /**
     * 层级保护：当前操作者不能删除/改造自己；普通管理员不能操作超级管理员；
     * 只有超级管理员之间不允许互相删除（同样禁止删自己）。
     */
    private void guardManage(Long targetId) {
        SecurityUser cur = currentUser();
        if (cur.getUserId().equals(targetId)) {
            throw new BusinessException(ResultCode.NO_PERMISSION_OPERATE, "不能删除或改造自己的账号");
        }
        if (isSuperAdmin(targetId) && !cur.getRoles().contains("SUPER_ADMIN")) {
            throw new BusinessException(ResultCode.NO_PERMISSION_OPERATE, "普通管理员不能操作超级管理员");
        }
    }

    private List<String> loadRoleCodes(Long userId) {
        List<Long> roleIds = userRoleMapper.selectList(
                        Wrappers.<SysUserRole>lambdaQuery().eq(SysUserRole::getUserId, userId))
                .stream().map(SysUserRole::getRoleId).collect(Collectors.toList());
        if (roleIds.isEmpty()) {
            return List.of();
        }
        Set<Long> ids = roleIds.stream().collect(Collectors.toSet());
        return roleMapper.selectBatchIds(ids).stream().map(SysRole::getRoleCode).toList();
    }
}
