package com.lab.reservation.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("consumables")
public class Consumable {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String name;
    private String unit;
    private Integer stock;
    private Integer lowThreshold;
    private Long labId;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    @TableLogic
    private Integer deleted;
}
