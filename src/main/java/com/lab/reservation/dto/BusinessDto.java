package com.lab.reservation.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.constraints.*;
import lombok.Data;

import java.time.LocalDateTime;

public class BusinessDto {

    @Data
    public static class EquipmentRequest {
        private Long labId;
        @NotBlank(message = "设备名称不能为空")
        private String name;
        private String type;
        private String model;
        private String status;
        private String description;
    }

    @Data
    public static class ReservationRequest {
        @NotNull(message = "设备 id 不能为空")
        private Long equipmentId;
        @NotNull(message = "开始时间不能为空")
        @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
        private LocalDateTime startTime;
        @NotNull(message = "结束时间不能为空")
        @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
        private LocalDateTime endTime;
        private String purpose;
    }

    @Data
    public static class ApprovalRequest {
        /** true 通过，false 驳回 */
        @NotNull(message = "审批结果不能为空")
        private Boolean approved;
        /** 驳回时必填 */
        private String reason;
    }

    @Data
    public static class ConsumableRequest {
        @NotBlank(message = "耗材名称不能为空")
        private String name;
        private String unit;
        @Min(value = 0, message = "库存不能为负")
        private Integer stock;
        private Integer lowThreshold;
        private Long labId;
    }

    @Data
    public static class ConsumableRestockRequest {
        @NotNull(message = "补充数量不能为空")
        @Min(value = 1, message = "补充数量至少为 1")
        private Integer quantity;
    }

    @Data
    public static class ConsumableIssueRequest {
        @NotNull(message = "耗材 id 不能为空")
        private Long consumableId;
        @NotNull(message = "领用数量不能为空")
        @Min(value = 1, message = "领用数量至少为 1")
        private Integer quantity;
        private String purpose;
    }

    @Data
    public static class RepairRequest {
        @NotNull(message = "设备 id 不能为空")
        private Long equipmentId;
        @NotBlank(message = "故障描述不能为空")
        private String faultDesc;
    }

    @Data
    public static class RepairHandleRequest {
        /** ASSIGNED / REPAIRING / COMPLETED / ACCEPTED */
        @NotBlank(message = "目标状态不能为空")
        private String status;
        private Long assigneeId;
        private String resultDesc;
    }
}
