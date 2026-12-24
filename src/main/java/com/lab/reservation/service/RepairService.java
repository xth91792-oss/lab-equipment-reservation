package com.lab.reservation.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.lab.reservation.dto.BusinessDto;
import com.lab.reservation.entity.RepairOrder;

public interface RepairService {
    RepairOrder report(BusinessDto.RepairRequest req);
    RepairOrder handle(Long id, BusinessDto.RepairHandleRequest req);
    Page<RepairOrder> page(int page, int size, String status);
}
