package com.campuscourt.backend.fault.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record FaultReportRequest(@NotNull @Positive Long courtId,
                                 @NotBlank @Size(max = 30) String faultType,
                                 @NotBlank @Size(max = 2000) String description) {
}
