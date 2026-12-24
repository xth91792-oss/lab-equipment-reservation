package com.lab.reservation.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.lab.reservation.common.PageResult;
import com.lab.reservation.common.Result;
import com.lab.reservation.dto.BusinessDto;
import com.lab.reservation.entity.Consumable;
import com.lab.reservation.entity.ConsumableRecord;
import com.lab.reservation.service.ConsumableService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/consumables")
public class ConsumableController {
    private final ConsumableService consumableService;
    public ConsumableController(ConsumableService consumableService) { this.consumableService = consumableService; }

    @GetMapping
    public Result<PageResult<Consumable>> page(@RequestParam(defaultValue = "1") int page,
                                               @RequestParam(defaultValue = "10") int size,
                                               @RequestParam(required = false) Long labId,
                                               @RequestParam(required = false) String keyword) {
        Page<Consumable> p = consumableService.page(page, size, labId, keyword);
        return Result.ok(new PageResult<>(p.getTotal(), p.getCurrent(), p.getSize(), p.getRecords()));
    }

    @GetMapping("/low-stock")
    public Result<List<Consumable>> lowStock() {
        return Result.ok(consumableService.lowStockList());
    }

    @PostMapping
    public Result<Consumable> create(@Valid @RequestBody BusinessDto.ConsumableRequest req) {
        return Result.ok(consumableService.create(req));
    }

    @PostMapping("/{id}/restock")
    public Result<Consumable> restock(@PathVariable Long id,
                                      @Valid @RequestBody BusinessDto.ConsumableRestockRequest req) {
        return Result.ok(consumableService.restock(id, req));
    }

    @PostMapping("/issue")
    public Result<ConsumableRecord> issue(@Valid @RequestBody BusinessDto.ConsumableIssueRequest req) {
        return Result.ok(consumableService.issue(req));
    }

    @GetMapping("/records/my")
    public Result<PageResult<ConsumableRecord>> myRecords(@RequestParam(defaultValue = "1") int page,
                                                          @RequestParam(defaultValue = "10") int size) {
        Page<ConsumableRecord> p = consumableService.myRecords(page, size);
        return Result.ok(new PageResult<>(p.getTotal(), p.getCurrent(), p.getSize(), p.getRecords()));
    }
}
