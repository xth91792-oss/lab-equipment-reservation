package com.lab.reservation.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("consumable_records")
public class ConsumableRecord {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long consumableId;
    private Long userId;
    private Integer quantity;
    private String purpose;
    private LocalDateTime createdAt;
}
