
package com.campuscourt.backend.auth.controller;

import com.campuscourt.backend.auth.dto.RegisterRequest;
import com.campuscourt.backend.auth.service.AuthService;
import com.campuscourt.backend.auth.vo.RegisterVO;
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
}
