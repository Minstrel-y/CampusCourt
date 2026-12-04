package com.campuscourt.backend.booking.vo;

import lombok.Data;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

@Data
public class BookingDetailVO {
    private Long bookingId;
    private Long courtId;
    private String courtName;
    private String courtLocation;
    private LocalDate bookingDate;
    private Long slotId;
    private LocalTime startTime;
    private LocalTime endTime;
    private String status;
    private String bookingType;
    private Long applicationId;
    private String applicantName;
    private String contactPhone;
    private String organization;
    private String activityName;
    private Integer participantCount;
    private String applicationReason;
    private LocalDateTime applicationCreatedAt;
    private LocalDateTime createdAt;
    private LocalDateTime cancelledAt;
}
