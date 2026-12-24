package com.lab.reservation.task;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.lab.reservation.entity.Reservation;
import com.lab.reservation.mapper.ReservationMapper;
import com.lab.reservation.service.CreditService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 定时任务：每 10 分钟跑一次。
 *  1. 已通过、结束时间已过、已签到 -> COMPLETED（正常用完）
 *  2. 已通过、结束时间已过、未签到 -> NOSHOW 爽约，扣 10 分
 *  3. 待审批、开始时间已过 -> 自动取消，避免一直占着待审批列表
 */
@Component
public class ReservationTask {

    private final ReservationMapper reservationMapper;
    private final CreditService creditService;

    @Value("${business.credit-noshow-deduct:10}")
    private int noshowDeduct;

    public ReservationTask(ReservationMapper reservationMapper, CreditService creditService) {
        this.reservationMapper = reservationMapper;
        this.creditService = creditService;
    }

    @Scheduled(cron = "0 */10 * * * ?")
    @Transactional(rollbackFor = Exception.class)
    public void handleExpiredReservations() {
        LocalDateTime now = LocalDateTime.now();

        List<Reservation> expired = reservationMapper.selectList(new LambdaQueryWrapper<Reservation>()
                .eq(Reservation::getStatus, "APPROVED")
                .lt(Reservation::getEndTime, now));
        for (Reservation r : expired) {
            if (Integer.valueOf(1).equals(r.getCheckedIn())) {
                r.setStatus("COMPLETED");
                reservationMapper.updateById(r);
            } else {
                r.setStatus("NOSHOW");
                reservationMapper.updateById(r);
                creditService.deduct(r.getUserId(), noshowDeduct, "预约爽约", r.getId());
            }
        }

        List<Reservation> stalePending = reservationMapper.selectList(new LambdaQueryWrapper<Reservation>()
                .eq(Reservation::getStatus, "PENDING")
                .lt(Reservation::getStartTime, now));
        for (Reservation r : stalePending) {
            r.setStatus("CANCELLED");
            reservationMapper.updateById(r);
        }
    }
}
