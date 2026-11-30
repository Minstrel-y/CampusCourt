package com.campuscourt.backend.booking.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("booking")
public class Booking {
    @TableId(value = "booking_id", type = IdType.AUTO)
    private Long bookingId;
    private Long userId;
    private Long courtId;
    private LocalDate bookingDate;
    private Long slotId;
    private String status;
    private String bookingType;
    private Long applicationId;
    private LocalDateTime createdAt;
    private LocalDateTime cancelledAt;
}
