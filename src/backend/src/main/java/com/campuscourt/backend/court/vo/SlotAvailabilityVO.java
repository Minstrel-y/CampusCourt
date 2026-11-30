package com.campuscourt.backend.court.vo;

import java.time.LocalTime;
import lombok.Data;

@Data
public class SlotAvailabilityVO {
    private Long slotId;
    private LocalTime startTime;
    private LocalTime endTime;
    private String status;
}
