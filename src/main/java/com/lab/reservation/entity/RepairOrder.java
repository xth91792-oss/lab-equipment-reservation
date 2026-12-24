package com.lab.reservation.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 维修工单：REPORTED 已报修 / ASSIGNED 已指派 / REPAIRING 维修中
 *          / COMPLETED 已修好 / ACCEPTED 已验收
 * 报修时设备自动置为 MAINTENANCE，验收后恢复 AVAILABLE。
 */
@Data
@TableName("repair_orders")
public class RepairOrder {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long equipmentId;
    private Long reporterId;
    private Long assigneeId;
    private String faultDesc;
    private String status;
    private String resultDesc;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    @TableLogic
    private Integer deleted;
}
