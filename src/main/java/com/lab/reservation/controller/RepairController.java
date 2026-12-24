package com.lab.reservation.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.lab.reservation.common.PageResult;
import com.lab.reservation.common.Result;
import com.lab.reservation.dto.BusinessDto;
import com.lab.reservation.entity.RepairOrder;
import com.lab.reservation.service.RepairService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/repairs")
public class RepairController {
    private final RepairService repairService;
    public RepairController(RepairService repairService) { this.repairService = repairService; }

    @PostMapping
    public Result<RepairOrder> report(@Valid @RequestBody BusinessDto.RepairRequest req) {
        return Result.ok(repairService.report(req));
    }

    @PostMapping("/{id}/handle")
    public Result<RepairOrder> handle(@PathVariable Long id, @Valid @RequestBody BusinessDto.RepairHandleRequest req) {
        return Result.ok(repairService.handle(id, req));
    }

    @GetMapping
    public Result<PageResult<RepairOrder>> page(@RequestParam(defaultValue = "1") int page,
                                                @RequestParam(defaultValue = "10") int size,
                                                @RequestParam(required = false) String status) {
        Page<RepairOrder> p = repairService.page(page, size, status);
        return Result.ok(new PageResult<>(p.getTotal(), p.getCurrent(), p.getSize(), p.getRecords()));
    }
}
