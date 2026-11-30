package com.campuscourt.backend.user;

import com.campuscourt.backend.auth.service.AuthService;
import com.campuscourt.backend.user.entity.SysUser;
import com.campuscourt.backend.user.mapper.SysUserMapper;
import com.campuscourt.backend.user.service.AdminUserService;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AdminUserServiceTest {
    @Test
    void cannotChangeAdminAccount() {
        SysUserMapper mapper = mock(SysUserMapper.class);
        SysUser user = new SysUser();
        user.setUserId(1L);
        user.setRole("ADMIN");
        when(mapper.lock(1L)).thenReturn(user);
        AdminUserService service = new AdminUserService(mock(AuthService.class), mapper);
        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> service.setRole(1L, "INSPECTOR"));
        assertEquals(HttpStatus.FORBIDDEN, error.getStatusCode());
        verify(mapper, never()).setStaffRole(any(), any());
    }

    @Test
    void cannotAssignAdminThroughStaffEndpoint() {
        SysUserMapper mapper = mock(SysUserMapper.class);
        AdminUserService service = new AdminUserService(mock(AuthService.class), mapper);
        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> service.setRole(2L, "ADMIN"));
        assertEquals(HttpStatus.BAD_REQUEST, error.getStatusCode());
    }
}
