package com.campuscourt.backend.application.dto;

import jakarta.validation.constraints.NotNull;

public record ReviewRequest(@NotNull Boolean approved, String reason) {
}
