package com.campuscourt.backend.application.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("special_application")
public class SpecialApplication {
    @TableId(value = "application_id", type = IdType.AUTO)
    private Long applicationId;
    private Long userId;
    private String applicantName;
    private String contactPhone;
    private String organization;
    private String activityName;
    private Integer participantCount;
    private String applicationReason;
    private String status;
    private LocalDateTime createdAt;
    private LocalDateTime expiresAt;
    private Long reviewedBy;
    private LocalDateTime reviewedAt;
    private String rejectReason;
}
