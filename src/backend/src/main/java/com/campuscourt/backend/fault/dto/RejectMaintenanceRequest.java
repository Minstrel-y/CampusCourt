package com.campuscourt.backend.fault.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RejectMaintenanceRequest(@NotBlank @Size(max = 255) String reason) {
}
