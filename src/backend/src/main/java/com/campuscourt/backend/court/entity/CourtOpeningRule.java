package com.campuscourt.backend.court.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import java.time.LocalTime;

@Data
@TableName("court_opening_rule")
public class CourtOpeningRule {
    @TableId(value = "rule_id", type = IdType.AUTO)
    private Long ruleId;
    private Long courtId;
    private Integer weekday;
    private LocalTime startTime;
    private LocalTime endTime;
    private String status;
}
