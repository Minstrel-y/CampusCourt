
package com.campuscourt.backend.auth.controller;

import com.campuscourt.backend.auth.dto.RegisterRequest;
import com.campuscourt.backend.auth.dto.LoginRequest;
import com.campuscourt.backend.auth.service.AuthService;
import com.campuscourt.backend.auth.vo.LoginVO;
import com.campuscourt.backend.auth.vo.RegisterVO;
import com.campuscourt.backend.auth.vo.UserVO;
import com.campuscourt.backend.common.result.Result;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register")
    public ResponseEntity<Result<RegisterVO>> register(@Valid @RequestBody RegisterRequest request) {
        Long userId = authService.register(request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(Result.success(new RegisterVO(userId)));
    }

    @PostMapping("/login")
    public Result<LoginVO> login(@Valid @RequestBody LoginRequest request) {
        return Result.success(authService.login(request));
    }

    @PostMapping("/logout")
    public Result<Void> logout() {
        authService.logout();
        return Result.success(null);
    }

    @GetMapping("/me")
    public Result<UserVO> me() {
        return Result.success(authService.currentUser());
    }
}
