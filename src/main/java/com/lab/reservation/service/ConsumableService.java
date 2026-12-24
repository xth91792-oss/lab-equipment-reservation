package com.lab.reservation.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.lab.reservation.dto.BusinessDto;
import com.lab.reservation.entity.Consumable;
import com.lab.reservation.entity.ConsumableRecord;

import java.util.List;

public interface ConsumableService {
    Page<Consumable> page(int page, int size, Long labId, String keyword);
    List<Consumable> lowStockList();
    Consumable create(BusinessDto.ConsumableRequest req);
    Consumable restock(Long id, BusinessDto.ConsumableRestockRequest req);
    ConsumableRecord issue(BusinessDto.ConsumableIssueRequest req);
    Page<ConsumableRecord> myRecords(int page, int size);
}
