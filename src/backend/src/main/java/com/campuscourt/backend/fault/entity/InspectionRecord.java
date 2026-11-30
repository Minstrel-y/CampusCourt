package com.campuscourt.backend.fault.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("inspection_record")
public class InspectionRecord {
    @TableId(value = "inspection_id", type = IdType.AUTO)
    private Long inspectionId;
    private Long reportId;
    private Long inspectorId;
    private String result;
    private String severity;
    private String description;
    private LocalDateTime inspectedAt;
}
