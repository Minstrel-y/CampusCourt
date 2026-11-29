
package com.campuscourt.backend.court.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("court")
public class Court {

    @TableId
    private Long courtId;

    private String courtName;

    private String location;

    private String status;

    private String description;
}
