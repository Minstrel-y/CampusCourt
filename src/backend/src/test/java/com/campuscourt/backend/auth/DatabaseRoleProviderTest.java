package com.campuscourt.backend.auth;

import com.campuscourt.backend.auth.service.DatabaseRoleProvider;
import com.campuscourt.backend.user.entity.SysUser;
import com.campuscourt.backend.user.mapper.SysUserMapper;
import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class DatabaseRoleProviderTest {
    @Test
    void readsActiveRoleFromDatabase() {
        SysUserMapper users = mock(SysUserMapper.class);
        SysUser user = new SysUser();
        user.setRole("INSPECTOR");
        user.setStatus("ACTIVE");
        when(users.selectById(7L)).thenReturn(user);
        assertEquals(List.of("INSPECTOR"), new DatabaseRoleProvider(users).getRoleList("7", "login"));
        user.setStatus("DISABLED");
        assertEquals(List.of(), new DatabaseRoleProvider(users).getRoleList("7", "login"));
    }
}
