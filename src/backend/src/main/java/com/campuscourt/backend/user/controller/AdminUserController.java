package com.campuscourt.backend.user.controller;

import com.campuscourt.backend.common.result.Result;
import com.campuscourt.backend.user.dto.UserRoleRequest;
import com.campuscourt.backend.user.dto.UserStatusRequest;
import com.campuscourt.backend.user.service.AdminUserService;
import com.campuscourt.backend.user.vo.ManagedUserVO;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/admin/users")
public class AdminUserController {
    private final AdminUserService service;

    public AdminUserController(AdminUserService service) {
        this.service = service;
    }

    @GetMapping
    public Result<List<ManagedUserVO>> list() {
        return Result.success(service.list());
    }

    @PostMapping("/{id}/role")
    public Result<ManagedUserVO> setRole(@PathVariable Long id, @Valid @RequestBody UserRoleRequest request) {
        return Result.success(service.setRole(id, request.role()));
    }

    @PostMapping("/{id}/status")
    public Result<ManagedUserVO> setStatus(@PathVariable Long id, @Valid @RequestBody UserStatusRequest request) {
        return Result.success(service.setStatus(id, request.status()));
    }
}
