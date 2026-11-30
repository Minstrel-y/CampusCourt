
package com.campuscourt.backend.auth.service;

import com.campuscourt.backend.auth.dto.RegisterRequest;

public interface AuthService {

    Long register(RegisterRequest request);
}
