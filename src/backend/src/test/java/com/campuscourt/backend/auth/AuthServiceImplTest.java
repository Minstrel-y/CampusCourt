package com.campuscourt.backend.auth;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.campuscourt.backend.auth.dto.LoginRequest;
import com.campuscourt.backend.auth.dto.RegisterRequest;
import com.campuscourt.backend.auth.service.impl.AuthServiceImpl;
import com.campuscourt.backend.auth.service.TokenSession;
import com.campuscourt.backend.user.entity.SysUser;
import com.campuscourt.backend.user.mapper.SysUserMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class AuthServiceImplTest {
    private SysUserMapper mapper;
    private TokenSession tokens;
    private AuthServiceImpl service;

    @BeforeEach
    void setUp() {
        mapper = mock(SysUserMapper.class);
        tokens = mock(TokenSession.class);
        service = new AuthServiceImpl(mapper, tokens);
    }

    @Test
    void registerStoresHashAndUserRole() {
        when(mapper.selectCount(any(Wrapper.class))).thenReturn(0L);
        when(mapper.insert(any(SysUser.class))).thenAnswer(invocation -> {
            SysUser user = invocation.getArgument(0);
            assertEquals("USER", user.getRole());
            assertEquals("ACTIVE", user.getStatus());
            assertNotEquals("password123", user.getPasswordHash());
            assertTrue(new BCryptPasswordEncoder().matches("password123", user.getPasswordHash()));
            user.setUserId(7L);
            return 1;
        });
        assertEquals(7L, service.register(new RegisterRequest("student", "password123", null)));
    }

    @Test
    void duplicateUsernameIsConflict() {
        when(mapper.selectCount(any(Wrapper.class))).thenReturn(1L);
        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> service.register(new RegisterRequest("student", "password123", null)));
        assertEquals(HttpStatus.CONFLICT, error.getStatusCode());
        verify(mapper, never()).insert(any(SysUser.class));
    }

    @Test
    void wrongPasswordIsUnauthorized() {
        SysUser user = user("ACTIVE");
        when(mapper.selectOne(any(Wrapper.class))).thenReturn(user);
        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> service.login(new LoginRequest("student", "wrong")));
        assertEquals(HttpStatus.UNAUTHORIZED, error.getStatusCode());
    }

    @Test
    void disabledAccountIsForbidden() {
        when(mapper.selectOne(any(Wrapper.class))).thenReturn(user("DISABLED"));
        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> service.login(new LoginRequest("student", "password123")));
        assertEquals(HttpStatus.FORBIDDEN, error.getStatusCode());
    }

    @Test
    void loginReturnsTokenWithoutPasswordHash() {
        when(mapper.selectOne(any(Wrapper.class))).thenReturn(user("ACTIVE"));
        when(tokens.login(7L)).thenReturn("test-token");
        var result = service.login(new LoginRequest("student", "password123"));
        assertEquals("test-token", result.token());
        assertEquals("USER", result.user().role());
        assertEquals(7L, result.user().userId());
        verify(tokens).login(7L);
    }

    @Test
    void currentUserRequiresLogin() {
        doThrow(new cn.dev33.satoken.exception.NotLoginException("test", "login", "default"))
                .when(tokens).checkLogin();
        assertThrows(cn.dev33.satoken.exception.NotLoginException.class, service::currentUser);
        verify(mapper, never()).selectById(any());
    }

    @Test
    void roleComesFromDatabase() {
        when(tokens.loginUserId()).thenReturn(7L);
        when(mapper.selectById(7L)).thenReturn(user("ACTIVE"));
        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> service.requireRole("ADMIN"));
        assertEquals(HttpStatus.FORBIDDEN, error.getStatusCode());
        assertEquals(7L, service.requireRole("USER"));
    }

    private SysUser user(String status) {
        SysUser user = new SysUser();
        user.setUserId(7L);
        user.setUserName("student");
        user.setRole("USER");
        user.setStatus(status);
        user.setPasswordHash(new BCryptPasswordEncoder().encode("password123"));
        return user;
    }
}
