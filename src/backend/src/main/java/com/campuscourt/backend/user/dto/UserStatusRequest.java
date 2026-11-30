package com.campuscourt.backend.user.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

public record UserStatusRequest(@NotNull @Pattern(regexp = "ACTIVE|DISABLED") String status) {
}
