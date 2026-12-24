package com.lab.reservation.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.lab.reservation.common.PageResult;
import com.lab.reservation.common.Result;
import com.lab.reservation.dto.BusinessDto;
import com.lab.reservation.entity.Equipment;
import com.lab.reservation.service.EquipmentService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/equipment")
public class EquipmentController {
    private final EquipmentService equipmentService;
    public EquipmentController(EquipmentService equipmentService) { this.equipmentService = equipmentService; }

    @GetMapping
    public Result<PageResult<Equipment>> page(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) Long labId,
            @RequestParam(required = false) String type,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String keyword) {
        Page<Equipment> p = equipmentService.page(page, size, labId, type, status, keyword);
        return Result.ok(new PageResult<>(p.getTotal(), p.getCurrent(), p.getSize(), p.getRecords()));
    }

    @GetMapping("/{id}")
    public Result<Equipment> get(@PathVariable Long id) {
        return Result.ok(equipmentService.getById(id));
    }

    @PostMapping
    public Result<Equipment> create(@Valid @RequestBody BusinessDto.EquipmentRequest req) {
        return Result.ok(equipmentService.create(req));
    }

    @PutMapping("/{id}")
    public Result<Equipment> update(@PathVariable Long id, @Valid @RequestBody BusinessDto.EquipmentRequest req) {
        return Result.ok(equipmentService.update(id, req));
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        equipmentService.delete(id);
        return Result.ok();
    }
}
