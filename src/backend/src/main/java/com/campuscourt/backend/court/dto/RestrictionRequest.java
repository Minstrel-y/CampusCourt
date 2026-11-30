package com.campuscourt.backend.court.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.LocalDateTime;

public record RestrictionRequest(@NotNull LocalDateTime startAt, @NotNull LocalDateTime endAt,
                                 @NotBlank @Size(max = 255) String reason,
                                 @NotNull @Pattern(regexp = "MANUAL|SPECIAL_DATE") String restrictionType) {
}
