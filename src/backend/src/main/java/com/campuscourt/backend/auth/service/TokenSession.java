package com.campuscourt.backend.auth.service;

import cn.dev33.satoken.stp.StpUtil;
import org.springframework.stereotype.Component;

@Component
public class TokenSession {
    public String login(Long userId) {
        StpUtil.login(userId);
        return StpUtil.getTokenValue();
    }

    public void checkLogin() {
        StpUtil.checkLogin();
    }

    public Long loginUserId() {
        return StpUtil.getLoginIdAsLong();
    }

    public void logout() {
        StpUtil.logout();
    }

    public void checkRoleOr(String... roles) {
        StpUtil.checkRoleOr(roles);
    }
}
