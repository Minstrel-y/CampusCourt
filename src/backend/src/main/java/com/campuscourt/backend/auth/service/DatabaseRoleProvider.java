package com.campuscourt.backend.auth.service;

import cn.dev33.satoken.stp.StpInterface;
import com.campuscourt.backend.user.entity.SysUser;
import com.campuscourt.backend.user.mapper.SysUserMapper;
import org.springframework.stereotype.Component;
import java.util.List;

@Component
public class DatabaseRoleProvider implements StpInterface {
    private final SysUserMapper users;

    public DatabaseRoleProvider(SysUserMapper users) {
        this.users = users;
    }

    @Override
    public List<String> getPermissionList(Object loginId, String loginType) {
        return List.of();
    }

    @Override
    public List<String> getRoleList(Object loginId, String loginType) {
        try {
            SysUser user = users.selectById(Long.valueOf(loginId.toString()));
            return user != null && "ACTIVE".equals(user.getStatus()) ? List.of(user.getRole()) : List.of();
        } catch (NumberFormatException e) {
            return List.of();
        }
    }
}
