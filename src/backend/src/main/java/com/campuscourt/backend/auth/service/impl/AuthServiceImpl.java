
package com.campuscourt.backend.auth.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.campuscourt.backend.auth.dto.RegisterRequest;
import com.campuscourt.backend.auth.dto.LoginRequest;
import com.campuscourt.backend.auth.service.AuthService;
import com.campuscourt.backend.auth.service.TokenSession;
import com.campuscourt.backend.auth.vo.LoginVO;
import com.campuscourt.backend.auth.vo.UserVO;
import com.campuscourt.backend.user.entity.SysUser;
import com.campuscourt.backend.user.mapper.SysUserMapper;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;

@Service
public class AuthServiceImpl implements AuthService {

    private final SysUserMapper userMapper;
    private final TokenSession tokenSession;

    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    public AuthServiceImpl(SysUserMapper userMapper, TokenSession tokenSession) {
        this.userMapper = userMapper;
        this.tokenSession = tokenSession;
    }

    @Override
    @Transactional
    public Long register(RegisterRequest request) {

        LambdaQueryWrapper<SysUser> wrapper = new LambdaQueryWrapper<>();

        wrapper.eq(SysUser::getUserName, request.userName());

        if (userMapper.selectCount(wrapper) > 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "用户名已存在");
        }

        SysUser user = new SysUser();
        user.setUserName(request.userName());
        user.setPasswordHash(
                passwordEncoder.encode(request.password())
        );
        user.setPhone(request.phone());
        user.setRole("USER");
        user.setStatus("ACTIVE");

        try {
            userMapper.insert(user);
        } catch (DuplicateKeyException e) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "用户名已存在", e);
        }

        return user.getUserId();
    }

    @Override
    public LoginVO login(LoginRequest request) {
        SysUser user = userMapper.selectOne(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getUserName, request.userName()));
        if (user == null || !passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "用户名或密码错误");
        }
        if (!"ACTIVE".equals(user.getStatus())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "账号已禁用");
        }
        return new LoginVO(tokenSession.login(user.getUserId()), toVO(user));
    }

    @Override
    public void logout() {
        tokenSession.checkLogin();
        tokenSession.logout();
    }

    @Override
    public UserVO currentUser() {
        return toVO(requireActiveUser());
    }

    @Override
    public Long requireRole(String... roles) {
        SysUser user = requireActiveUser();
        if (Arrays.stream(roles).noneMatch(role -> role.equals(user.getRole()))) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "无操作权限");
        }
        tokenSession.checkRoleOr(roles);
        return user.getUserId();
    }

    private SysUser requireActiveUser() {
        tokenSession.checkLogin();
        SysUser user = userMapper.selectById(tokenSession.loginUserId());
        if (user == null || !"ACTIVE".equals(user.getStatus())) {
            tokenSession.logout();
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "账号不存在或已禁用");
        }
        return user;
    }

    private UserVO toVO(SysUser user) {
        return new UserVO(user.getUserId(), user.getUserName(), user.getPhone(), user.getRole());
    }
}
