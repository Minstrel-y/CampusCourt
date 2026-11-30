package com.campuscourt.backend.user.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.campuscourt.backend.auth.service.AuthService;
import com.campuscourt.backend.user.entity.SysUser;
import com.campuscourt.backend.user.mapper.SysUserMapper;
import com.campuscourt.backend.user.vo.ManagedUserVO;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.util.List;

@Service
public class AdminUserService {
    private final AuthService auth;
    private final SysUserMapper users;

    public AdminUserService(AuthService auth, SysUserMapper users) {
        this.auth = auth;
        this.users = users;
    }

    public List<ManagedUserVO> list() {
        auth.requireRole("ADMIN");
        return users.selectList(new LambdaQueryWrapper<SysUser>().orderByAsc(SysUser::getUserId))
                .stream().map(ManagedUserVO::from).toList();
    }

    @Transactional
    public ManagedUserVO setRole(Long id, String role) {
        auth.requireRole("ADMIN");
        if (!"USER".equals(role) && !"INSPECTOR".equals(role)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "身份不合法");
        }
        SysUser user = users.lock(id);
        if (user == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "用户不存在");
        if ("ADMIN".equals(user.getRole())) throw new ResponseStatusException(HttpStatus.FORBIDDEN, "不能修改管理员身份");
        if (users.setStaffRole(id, role) != 1) throw new ResponseStatusException(HttpStatus.CONFLICT, "用户状态已变化");
        user.setRole(role);
        return ManagedUserVO.from(user);
    }

    @Transactional
    public ManagedUserVO setStatus(Long id, String status) {
        auth.requireRole("ADMIN");
        if (!"ACTIVE".equals(status) && !"DISABLED".equals(status)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "状态不合法");
        }
        SysUser user = users.lock(id);
        if (user == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "用户不存在");
        if ("ADMIN".equals(user.getRole())) throw new ResponseStatusException(HttpStatus.FORBIDDEN, "不能修改管理员状态");
        if (users.setNonAdminStatus(id, status) != 1) throw new ResponseStatusException(HttpStatus.CONFLICT, "用户状态已变化");
        user.setStatus(status);
        return ManagedUserVO.from(user);
    }
}
