package com.lab.reservation.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

/** 信用分变动记录：扣分 / 加分都要留痕，方便申诉和查询 */
@Data
@TableName("credit_records")
public class CreditRecord {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long userId;
    private Integer changeValue;
    private String reason;
    private Long relatedId;
    private LocalDateTime createdAt;
}
