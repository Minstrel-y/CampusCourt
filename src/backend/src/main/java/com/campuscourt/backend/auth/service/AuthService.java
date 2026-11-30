
package com.campuscourt.backend.auth.service;

import com.campuscourt.backend.auth.dto.RegisterRequest;
import com.campuscourt.backend.auth.dto.LoginRequest;
import com.campuscourt.backend.auth.vo.LoginVO;
import com.campuscourt.backend.auth.vo.UserVO;

public interface AuthService {

    Long register(RegisterRequest request);
    LoginVO login(LoginRequest request);
    void logout();
    UserVO currentUser();
    Long requireRole(String... roles);
}
