package com.mindcare.security;

import lombok.Getter;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/** Spring Security 主体，携带 userId / 角色 / 权限点 */
@Getter
public class SecurityUser extends User {
    private final Long userId;
    private final String realName;
    private final List<String> roles;
    private final List<String> permissions;

    public SecurityUser(Long userId, String username, String password, String realName,
                        List<String> roles, List<String> permissions, boolean enabled) {
        super(username, password, enabled, true, true, true, buildAuthorities(roles, permissions));
        this.userId = userId;
        this.realName = realName;
        this.roles = roles;
        this.permissions = permissions;
    }

    private static Collection<? extends GrantedAuthority> buildAuthorities(List<String> roles,
                                                                           List<String> permissions) {
        List<GrantedAuthority> list = new ArrayList<>();
        roles.forEach(r -> list.add(new SimpleGrantedAuthority("ROLE_" + r)));
        permissions.forEach(p -> list.add(new SimpleGrantedAuthority(p)));
        return list;
    }
}
