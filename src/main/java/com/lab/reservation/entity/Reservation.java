package com.lab.reservation.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 预约：PENDING 待审批 / APPROVED 已通过 / REJECTED 已驳回
 *       / CANCELLED 已取消 / COMPLETED 已完成 / NOSHOW 爽约
 */
@Data
@TableName("reservations")
public class Reservation {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long userId;
    private Long equipmentId;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private String purpose;
    private String status;
    private Integer checkedIn; // 0 未签到 1 已签到，签到后过期按已完成处理，未签到按爽约处理
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    @TableLogic
    private Integer deleted;
}
