package com.lab.reservation.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

/** 审批记录：每次审批都留痕，驳回必须写理由 */
@Data
@TableName("approvals")
public class Approval {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long reservationId;
    private Long approverId;
    private String result; // APPROVED / REJECTED
    private String reason;
    private LocalDateTime createdAt;
}
