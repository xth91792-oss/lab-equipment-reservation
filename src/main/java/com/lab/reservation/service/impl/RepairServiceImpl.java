package com.lab.reservation.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.lab.reservation.dto.BusinessDto;
import com.lab.reservation.entity.Equipment;
import com.lab.reservation.entity.RepairOrder;
import com.lab.reservation.exception.BusinessException;
import com.lab.reservation.mapper.EquipmentMapper;
import com.lab.reservation.mapper.RepairOrderMapper;
import com.lab.reservation.service.RepairService;
import com.lab.reservation.util.CurrentUser;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.Set;

@Service
public class RepairServiceImpl implements RepairService {

    // 允许的状态流转：REPORTED -> ASSIGNED -> REPAIRING -> COMPLETED -> ACCEPTED
    private static final Set<String> VALID_STATUS =
            Set.of("ASSIGNED", "REPAIRING", "COMPLETED", "ACCEPTED");

    private final RepairOrderMapper repairOrderMapper;
    private final EquipmentMapper equipmentMapper;

    public RepairServiceImpl(RepairOrderMapper repairOrderMapper, EquipmentMapper equipmentMapper) {
        this.repairOrderMapper = repairOrderMapper;
        this.equipmentMapper = equipmentMapper;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public RepairOrder report(BusinessDto.RepairRequest req) {
        Equipment e = equipmentMapper.selectById(req.getEquipmentId());
        if (e == null) {
            throw new BusinessException(404, "设备不存在");
        }
        RepairOrder order = new RepairOrder();
        order.setEquipmentId(req.getEquipmentId());
        order.setReporterId(CurrentUser.id());
        order.setFaultDesc(req.getFaultDesc());
        order.setStatus("REPORTED");
        repairOrderMapper.insert(order);
        // 报修后设备置为维修中，避免继续被预约
        e.setStatus("MAINTENANCE");
        equipmentMapper.updateById(e);
        return order;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public RepairOrder handle(Long id, BusinessDto.RepairHandleRequest req) {
        if (!CurrentUser.isTeacherOrAdmin()) {
            throw new BusinessException(403, "只有老师或管理员可以处理维修工单");
        }
        if (!VALID_STATUS.contains(req.getStatus())) {
            throw new BusinessException("非法状态：" + req.getStatus());
        }
        RepairOrder order = repairOrderMapper.selectById(id);
        if (order == null) {
            throw new BusinessException(404, "工单不存在");
        }
        if ("ACCEPTED".equals(order.getStatus())) {
            throw new BusinessException("工单已验收，不能再处理");
        }
        order.setStatus(req.getStatus());
        if (req.getAssigneeId() != null) {
            order.setAssigneeId(req.getAssigneeId());
        }
        if (req.getResultDesc() != null) {
            order.setResultDesc(req.getResultDesc());
        }
        repairOrderMapper.updateById(order);
        // 验收后设备恢复可用
        if ("ACCEPTED".equals(req.getStatus())) {
            Equipment e = equipmentMapper.selectById(order.getEquipmentId());
            if (e != null && "MAINTENANCE".equals(e.getStatus())) {
                e.setStatus("AVAILABLE");
                equipmentMapper.updateById(e);
            }
        }
        return order;
    }

    @Override
    public Page<RepairOrder> page(int page, int size, String status) {
        return repairOrderMapper.selectPage(new Page<>(page, size),
                new LambdaQueryWrapper<RepairOrder>()
                        .eq(StringUtils.hasText(status), RepairOrder::getStatus, status)
                        .orderByDesc(RepairOrder::getCreatedAt));
    }
}
