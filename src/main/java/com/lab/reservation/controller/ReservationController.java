package com.lab.reservation.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.lab.reservation.common.PageResult;
import com.lab.reservation.common.Result;
import com.lab.reservation.dto.BusinessDto;
import com.lab.reservation.entity.Reservation;
import com.lab.reservation.service.ReservationService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/reservations")
public class ReservationController {
    private final ReservationService reservationService;
    public ReservationController(ReservationService reservationService) { this.reservationService = reservationService; }

    @PostMapping
    public Result<Reservation> create(@Valid @RequestBody BusinessDto.ReservationRequest req) {
        return Result.ok(reservationService.create(req));
    }

    @PostMapping("/{id}/approve")
    public Result<Reservation> approve(@PathVariable Long id, @Valid @RequestBody BusinessDto.ApprovalRequest req) {
        return Result.ok(reservationService.approve(id, req));
    }

    @PostMapping("/{id}/check-in")
    public Result<Reservation> checkIn(@PathVariable Long id) {
        return Result.ok(reservationService.checkIn(id));
    }

    @PostMapping("/{id}/cancel")
    public Result<Reservation> cancel(@PathVariable Long id) {
        return Result.ok(reservationService.cancel(id));
    }

    @GetMapping("/my")
    public Result<PageResult<Reservation>> my(@RequestParam(defaultValue = "1") int page,
                                              @RequestParam(defaultValue = "10") int size) {
        Page<Reservation> p = reservationService.myPage(page, size);
        return Result.ok(new PageResult<>(p.getTotal(), p.getCurrent(), p.getSize(), p.getRecords()));
    }

    @GetMapping("/pending")
    public Result<PageResult<Reservation>> pending(@RequestParam(defaultValue = "1") int page,
                                                   @RequestParam(defaultValue = "10") int size) {
        Page<Reservation> p = reservationService.pendingPage(page, size);
        return Result.ok(new PageResult<>(p.getTotal(), p.getCurrent(), p.getSize(), p.getRecords()));
    }

    @GetMapping("/{id}")
    public Result<Reservation> get(@PathVariable Long id) {
        return Result.ok(reservationService.getById(id));
    }
}
