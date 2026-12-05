package com.campuscourt.backend.fault.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record InspectionRequest(
        @NotBlank @Pattern(regexp = "NO_FAULT|GENERAL_FAULT|EMERGENCY_FAULT") String result,
        @NotBlank @Size(max = 2000) String description) {
}
