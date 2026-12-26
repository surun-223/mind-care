package com.mindcare.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.mindcare.common.BusinessException;
import com.mindcare.common.ResultCode;
import com.mindcare.dto.LoginDTO;
import com.mindcare.dto.ProfileUpdateDTO;
import com.mindcare.dto.RegisterDTO;
import com.mindcare.entity.SysConfig;
import com.mindcare.entity.SysRole;
import com.mindcare.entity.SysUser;
import com.mindcare.entity.SysUserRole;
import com.mindcare.mapper.SysConfigMapper;
import com.mindcare.mapper.SysRoleMapper;
import com.mindcare.mapper.SysUserMapper;
import com.mindcare.mapper.SysUserRoleMapper;
import com.mindcare.security.CustomUserDetailsService;
import com.mindcare.security.JwtUtil;
import com.mindcare.security.SecurityUser;
import com.mindcare.service.AuthService;
import com.mindcare.vo.LoginVO;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private final AuthenticationManager authenticationManager;
    private final SysUserMapper userMapper;
    private final SysRoleMapper roleMapper;
    private final SysConfigMapper configMapper;
    private final SysUserRoleMapper userRoleMapper;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;
    private final CustomUserDetailsService userDetailsService;

    @Override
    public LoginVO login(LoginDTO dto) {
        Authentication authentication;
        try {
            authentication = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(dto.getUsername(), dto.getPassword()));
        } catch (BadCredentialsException e) {
            throw new BusinessException(ResultCode.PASSWORD_ERROR);
        }
        SecurityUser user = (SecurityUser) authentication.getPrincipal();
        SysUser dbUser = userMapper.selectById(user.getUserId());
        if (dbUser == null || dbUser.getStatus() != 1) {
            throw new BusinessException(ResultCode.USER_DISABLED);
        }
        SysUser entity = new SysUser();
        entity.setId(user.getUserId());
        entity.setLastLoginTime(LocalDateTime.now());
        userMapper.updateById(entity);

        String token = jwtUtil.generateToken(user);
        return new LoginVO(token, user.getUserId(), user.getUsername(), user.getRealName(),
                dbUser.getPhone(), dbUser.getEmail(), dbUser.getAvatar(),
                user.getRoles(), user.getPermissions());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void register(RegisterDTO dto) {
        Long exists = userMapper.selectCount(Wrappers.<SysUser>lambdaQuery()
                .eq(SysUser::getUsername, dto.getUsername()));
        if (exists != null && exists > 0) {
            throw new BusinessException(ResultCode.CONFLICT, "账号已被注册");
        }
        SysRole role = roleMapper.selectOne(Wrappers.<SysRole>lambdaQuery()
                .eq(SysRole::getRoleCode, dto.getRoleCode()));
        if (role == null || !List.of("STUDENT", "COUNSELOR", "ADMIN").contains(dto.getRoleCode())) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "仅支持学生、咨询师或管理员注册");
        }
        // 管理员注册必须校验超级管理员设置的邀请码，防止任意用户自封管理员
        if ("ADMIN".equals(dto.getRoleCode())) {
            SysConfig cfg = configMapper.selectOne(Wrappers.<SysConfig>lambdaQuery()
                    .eq(SysConfig::getConfigKey, "admin_register_code"));
            String expected = cfg == null ? null : cfg.getConfigValue();
            if (expected == null || expected.isBlank() || !expected.equals(dto.getInviteCode())) {
                throw new BusinessException(ResultCode.PARAM_ERROR, "管理员邀请码错误或未设置");
            }
        }

        SysUser user = new SysUser();
        user.setUsername(dto.getUsername());
        user.setPassword(passwordEncoder.encode(dto.getPassword()));
        user.setRealName(dto.getRealName());
        user.setPhone(dto.getPhone());
        user.setEmail(dto.getEmail());
        user.setStatus(1);
        // 咨询师注册后需管理员认证才可接单
        user.setCertification("COUNSELOR".equals(dto.getRoleCode()) ? 1 : 0);
        user.setGender(0);
        userMapper.insert(user);

        SysUserRole ur = new SysUserRole();
        ur.setUserId(user.getId());
        ur.setRoleId(role.getId());
        userRoleMapper.insert(ur);
        userDetailsService.clearPermissionCache(user.getUsername());
    }

    @Override
    public LoginVO currentUser() {
        SecurityUser user = currentSecurityUser();
        SysUser dbUser = userMapper.selectById(user.getUserId());
        return new LoginVO(null, user.getUserId(), user.getUsername(), user.getRealName(),
                dbUser == null ? null : dbUser.getPhone(), dbUser == null ? null : dbUser.getEmail(),
                dbUser == null ? null : dbUser.getAvatar(), user.getRoles(), user.getPermissions());
    }

    @Override
    public void changePassword(String oldPassword, String newPassword) {
        SecurityUser principal = currentSecurityUser();
        SysUser user = userMapper.selectById(principal.getUserId());
        if (user == null || !passwordEncoder.matches(oldPassword, user.getPassword())) {
            throw new BusinessException(ResultCode.PASSWORD_ERROR, "原密码错误");
        }
        if (newPassword == null || newPassword.length() < 6) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "新密码至少 6 位");
        }
        SysUser update = new SysUser();
        update.setId(user.getId());
        update.setPassword(passwordEncoder.encode(newPassword));
        userMapper.updateById(update);
    }

    @Override
    public void updateProfile(ProfileUpdateDTO dto) {
        SecurityUser principal = currentSecurityUser();
        // 用 UpdateWrapper 显式 set，允许把邮箱/头像清空（updateById 默认忽略 null 字段）
        userMapper.update(Wrappers.<SysUser>lambdaUpdate()
                .eq(SysUser::getId, principal.getUserId())
                .set(SysUser::getRealName, dto.getRealName())
                .set(SysUser::getPhone, dto.getPhone())
                .set(SysUser::getEmail, dto.getEmail())
                .set(SysUser::getAvatar, dto.getAvatar()));
    }

    private SecurityUser currentSecurityUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof SecurityUser user)) {
            throw new BusinessException(ResultCode.UNAUTHORIZED);
        }
        return user;
    }
}
