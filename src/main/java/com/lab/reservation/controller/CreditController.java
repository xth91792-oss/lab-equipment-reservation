package com.lab.reservation.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.lab.reservation.common.PageResult;
import com.lab.reservation.common.Result;
import com.lab.reservation.entity.CreditRecord;
import com.lab.reservation.service.CreditService;
import com.lab.reservation.util.CurrentUser;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/credit")
public class CreditController {
    private final CreditService creditService;
    public CreditController(CreditService creditService) { this.creditService = creditService; }

    @GetMapping("/score")
    public Result<Integer> score() {
        return Result.ok(creditService.getScore(CurrentUser.id()));
    }

    @GetMapping("/records")
    public Result<PageResult<CreditRecord>> records(@RequestParam(defaultValue = "1") int page,
                                                    @RequestParam(defaultValue = "10") int size) {
        Page<CreditRecord> p = creditService.myRecords(page, size);
        return Result.ok(new PageResult<>(p.getTotal(), p.getCurrent(), p.getSize(), p.getRecords()));
    }
}
