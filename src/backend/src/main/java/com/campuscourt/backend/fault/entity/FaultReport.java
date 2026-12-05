package com.campuscourt.backend.fault.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("fault_report")
public class FaultReport {
    @TableId(value = "report_id", type = IdType.AUTO)
    private Long reportId;
    private Long reporterId;
    private Long courtId;
    private String faultType;
    private String description;
    private String status;
    private String adminReason;
    private Long reviewedBy;
    private LocalDateTime reviewedAt;
    private LocalDateTime createdAt;
}
