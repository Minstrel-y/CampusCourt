package com.campuscourt.backend.court.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.time.LocalTime;

public record OpeningRuleRequest(@NotNull @Min(1) @Max(7) Integer weekday,
                                 @NotNull LocalTime startTime, @NotNull LocalTime endTime) {
}
