package com.campuscourt.backend.application.dto;

import com.campuscourt.backend.booking.dto.BookingRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import java.util.List;

public record SpecialApplicationRequest(@NotEmpty @Size(max = 20) List<@Valid BookingRequest> items) {
}
