package com.lab.reservation.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.lab.reservation.dto.BusinessDto;
import com.lab.reservation.entity.Equipment;
import com.lab.reservation.exception.BusinessException;
import com.lab.reservation.mapper.EquipmentMapper;
import com.lab.reservation.service.EquipmentService;
import com.lab.reservation.util.CurrentUser;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
public class EquipmentServiceImpl implements EquipmentService {

    private final EquipmentMapper equipmentMapper;

    public EquipmentServiceImpl(EquipmentMapper equipmentMapper) {
        this.equipmentMapper = equipmentMapper;
    }

    @Override
    public Page<Equipment> page(int page, int size, Long labId, String type, String status, String keyword) {
        LambdaQueryWrapper<Equipment> qw = new LambdaQueryWrapper<>();
        qw.eq(labId != null, Equipment::getLabId, labId)
          .eq(StringUtils.hasText(type), Equipment::getType, type)
          .eq(StringUtils.hasText(status), Equipment::getStatus, status)
          .like(StringUtils.hasText(keyword), Equipment::getName, keyword)
          .orderByDesc(Equipment::getCreatedAt);
        return equipmentMapper.selectPage(new Page<>(page, size), qw);
    }

    @Override
    public Equipment getById(Long id) {
        Equipment e = equipmentMapper.selectById(id);
        if (e == null) {
            throw new BusinessException(404, "设备不存在");
        }
        return e;
    }

    private void requireAdminOrTeacher() {
        if (!CurrentUser.isTeacherOrAdmin()) {
            throw new BusinessException(403, "只有老师或管理员可以管理设备");
        }
    }

    @Override
    public Equipment create(BusinessDto.EquipmentRequest req) {
        requireAdminOrTeacher();
        Equipment e = new Equipment();
        e.setLabId(req.getLabId());
        e.setName(req.getName());
        e.setType(req.getType());
        e.setModel(req.getModel());
        e.setStatus(req.getStatus() == null ? "AVAILABLE" : req.getStatus());
        e.setDescription(req.getDescription());
        equipmentMapper.insert(e);
        return e;
    }

    @Override
    public Equipment update(Long id, BusinessDto.EquipmentRequest req) {
        requireAdminOrTeacher();
        Equipment e = getById(id);
        if (req.getLabId() != null) e.setLabId(req.getLabId());
        if (req.getName() != null) e.setName(req.getName());
        if (req.getType() != null) e.setType(req.getType());
        if (req.getModel() != null) e.setModel(req.getModel());
        if (req.getStatus() != null) e.setStatus(req.getStatus());
        if (req.getDescription() != null) e.setDescription(req.getDescription());
        equipmentMapper.updateById(e);
        return e;
    }

    @Override
    public void delete(Long id) {
        requireAdminOrTeacher();
        getById(id);
        equipmentMapper.deleteById(id); // 逻辑删除（@TableLogic）
    }
}
