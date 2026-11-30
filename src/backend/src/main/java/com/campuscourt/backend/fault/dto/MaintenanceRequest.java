package com.campuscourt.backend.fault.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.time.LocalDateTime;

public record MaintenanceRequest(@NotNull @Positive Long inspectionId,
                                 @NotNull LocalDateTime startTime,
                                 @NotNull LocalDateTime endTime,
                                 String description) {
}
