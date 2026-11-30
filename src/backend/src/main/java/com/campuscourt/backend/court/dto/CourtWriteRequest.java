package com.campuscourt.backend.court.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CourtWriteRequest(@NotBlank @Size(max = 20) String courtName,
                                @NotBlank @Size(max = 20) String location,
                                @Size(max = 255) String description) {
}
