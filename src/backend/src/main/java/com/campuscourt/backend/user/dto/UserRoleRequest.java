package com.campuscourt.backend.user.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

public record UserRoleRequest(@NotNull @Pattern(regexp = "USER|INSPECTOR") String role) {
}
