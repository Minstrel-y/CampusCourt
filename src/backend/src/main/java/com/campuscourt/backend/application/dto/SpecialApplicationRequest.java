package com.campuscourt.backend.application.dto;

import com.campuscourt.backend.booking.dto.BookingRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.List;

public record SpecialApplicationRequest(
        @NotBlank @Size(max = 50) String applicantName,
        @NotBlank @Pattern(regexp = "1[3-9]\\d{9}", message = "联系电话格式不正确") String contactPhone,
        @Size(max = 100) String organization,
        @NotBlank @Size(max = 100) String activityName,
        @NotNull @Min(1) @Max(100) Integer participantCount,
        @NotBlank @Size(min = 10, max = 1000) String applicationReason,
        @NotEmpty @Size(max = 20) List<@Valid BookingRequest> items) {
}
