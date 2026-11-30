package com.campuscourt.backend.application.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import java.time.LocalDate;

@Data
@TableName("special_application_item")
public class SpecialApplicationItem {
    @TableId(value = "item_id", type = IdType.AUTO)
    private Long itemId;
    private Long applicationId;
    private Long courtId;
    private LocalDate bookingDate;
    private Long slotId;
}
