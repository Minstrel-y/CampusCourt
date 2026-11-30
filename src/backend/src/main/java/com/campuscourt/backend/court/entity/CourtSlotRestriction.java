package com.campuscourt.backend.court.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("court_slot_restriction")
public class CourtSlotRestriction {
    @TableId(value = "restriction_id", type = IdType.AUTO)
    private Long restrictionId;
    private Long courtId;
    private Long maintenanceId;
    private LocalDateTime startAt;
    private LocalDateTime endAt;
    private String reason;
    private String restrictionType;
    private String status;
    private LocalDateTime createdAt;
}
