package com.lab.reservation.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("labs")
public class Lab {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String name;
    private String building;
    private Long managerId;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    @TableLogic
    private Integer deleted;
}
