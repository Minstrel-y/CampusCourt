
package com.campuscourt.backend.auth.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.campuscourt.backend.auth.dto.RegisterRequest;
import com.campuscourt.backend.auth.service.AuthService;
import com.campuscourt.backend.user.entity.SysUser;
import com.campuscourt.backend.user.mapper.SysUserMapper;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

@Service
public class AuthServiceImpl implements AuthService {

    private final SysUserMapper userMapper;

    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    public AuthServiceImpl(SysUserMapper userMapper) {
        this.userMapper = userMapper;
    }

    @Override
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
}
