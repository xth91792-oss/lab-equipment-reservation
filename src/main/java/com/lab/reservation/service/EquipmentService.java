package com.lab.reservation.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.lab.reservation.dto.BusinessDto;
import com.lab.reservation.entity.Equipment;

public interface EquipmentService {
    Page<Equipment> page(int page, int size, Long labId, String type, String status, String keyword);
    Equipment getById(Long id);
    Equipment create(BusinessDto.EquipmentRequest req);
    Equipment update(Long id, BusinessDto.EquipmentRequest req);
    void delete(Long id);
}
