package com.campuscourt.backend.booking.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.time.LocalDate;

public record BookingRequest(@NotNull @Positive Long courtId,
                             @NotNull LocalDate bookingDate,
                             @NotNull @Positive Long slotId) {
}
