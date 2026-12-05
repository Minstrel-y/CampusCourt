package com.campuscourt.backend.fault.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

public record ExtendMaintenanceRequest(@NotNull LocalDateTime expectedEndTime,
                                       @NotNull LocalDateTime newEndTime,
                                       @NotBlank @Size(max = 255) String reason) {
}
