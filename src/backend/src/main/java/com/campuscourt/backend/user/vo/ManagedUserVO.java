package com.campuscourt.backend.user.vo;

import com.campuscourt.backend.user.entity.SysUser;

public record ManagedUserVO(Long userId, String userName, String phone, String role, String status) {
    public static ManagedUserVO from(SysUser user) {
        return new ManagedUserVO(user.getUserId(), user.getUserName(), user.getPhone(), user.getRole(), user.getStatus());
    }
}
