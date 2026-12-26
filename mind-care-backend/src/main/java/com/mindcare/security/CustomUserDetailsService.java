package com.mindcare.security;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.fasterxml.jackson.core.type.TypeReference;
import com.mindcare.entity.SysPermission;
import com.mindcare.entity.SysRole;
import com.mindcare.entity.SysRolePermission;
import com.mindcare.entity.SysUser;
import com.mindcare.entity.SysUserRole;
import com.mindcare.mapper.SysPermissionMapper;
import com.mindcare.mapper.SysRoleMapper;
import com.mindcare.mapper.SysRolePermissionMapper;
import com.mindcare.mapper.SysUserMapper;
import com.mindcare.mapper.SysUserRoleMapper;
import com.mindcare.util.RedisUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class CustomUserDetailsService implements UserDetailsService {

    private final SysUserMapper userMapper;
    private final SysUserRoleMapper userRoleMapper;
    private final SysRoleMapper roleMapper;
    private final SysRolePermissionMapper rolePermissionMapper;
    private final SysPermissionMapper permissionMapper;
    private final RedisUtil redisUtil;

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        SysUser user = userMapper.selectOne(Wrappers.<SysUser>lambdaQuery().eq(SysUser::getUsername, username));
        if (user == null) {
            throw new UsernameNotFoundException("用户不存在: " + username);
        }

        List<Long> roleIds = userRoleMapper.selectList(
                        Wrappers.<SysUserRole>lambdaQuery().eq(SysUserRole::getUserId, user.getId()))
                .stream().map(SysUserRole::getRoleId).toList();
        List<String> roles = roleIds.isEmpty() ? List.of() : roleMapper.selectBatchIds(roleIds)
                .stream().map(SysRole::getRoleCode).toList();

        String cacheKey = RedisUtil.Keys.PERMISSION + username;
        List<String> permissions = redisUtil.get(cacheKey, new TypeReference<List<String>>() {});
        if (permissions == null) {
            permissions = loadPermissions(roleIds);
            redisUtil.set(cacheKey, permissions, Duration.ofMinutes(30));
        }

        return new SecurityUser(user.getId(), user.getUsername(), user.getPassword(), user.getRealName(),
                roles, permissions, user.getStatus() == 1);
    }

    private List<String> loadPermissions(List<Long> roleIds) {
        if (roleIds.isEmpty()) {
            return List.of();
        }
        Set<Long> permissionIds = rolePermissionMapper.selectList(
                        Wrappers.<SysRolePermission>lambdaQuery().in(SysRolePermission::getRoleId, roleIds))
                .stream().map(SysRolePermission::getPermissionId).collect(Collectors.toSet());
        if (permissionIds.isEmpty()) {
            return List.of();
        }
        return permissionMapper.selectBatchIds(permissionIds)
                .stream().map(SysPermission::getPermissionCode).distinct().toList();
    }

    /** 角色/权限变更时调用，避免 30 分钟缓存造成权限滞留 */
    public void clearPermissionCache(String username) {
        redisUtil.delete(RedisUtil.Keys.PERMISSION + username);
    }
}
