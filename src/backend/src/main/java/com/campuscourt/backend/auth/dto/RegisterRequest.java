
package com.campuscourt.backend.auth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record RegisterRequest(

        @NotBlank(message = "用户名不能为空")
        @Size(min = 3, max = 50,
                message = "用户名长度应为3到50位")
        String userName,

        @NotBlank(message = "密码不能为空")
        @Size(min = 8, max = 72,
                message = "密码长度应为8到72位")
        String password,

        @Pattern(regexp = "^$|^1[3-9]\\d{9}$",
                message = "手机号格式不正确")
        String phone
) {
}
