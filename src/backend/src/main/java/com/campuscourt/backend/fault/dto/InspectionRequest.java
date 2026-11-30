package com.campuscourt.backend.fault.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record InspectionRequest(
        @NotBlank @Pattern(regexp = "NO_FAULT|GENERAL_FAULT|EMERGENCY_FAULT") String result,
        String description) {
}
