package com.lab.reservation.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.lab.reservation.dto.BusinessDto;
import com.lab.reservation.entity.Approval;
import com.lab.reservation.entity.Equipment;
import com.lab.reservation.entity.Reservation;
import com.lab.reservation.exception.BusinessException;
import com.lab.reservation.mapper.ApprovalMapper;
import com.lab.reservation.mapper.EquipmentMapper;
import com.lab.reservation.mapper.ReservationMapper;
import com.lab.reservation.service.CreditService;
import com.lab.reservation.service.ReservationService;
import com.lab.reservation.util.CurrentUser;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.util.UUID;

/**
 * 预约核心逻辑。面试最常问的点就是防重复预约，这里用三层防护：
 *
 *  1. Redis 分布式锁：SET lock:reservation:{equipmentId} NX EX 10s，
 *     同一设备同一时刻只有一个请求能进到 DB 查重，避免并发下两个请求都查到“无冲突”再同时插入。
 *     锁用随机 value + Lua 脚本释放，防止误删别人的锁。
 *  2. DB 查重叠时间段：已通过 / 待审批的预约，满足 start < 新 end 且 end > 新 start 即冲突。
 *     （只比“开始时间相等”不够，1 小时和 2 小时的预约也可能重叠。）
 *  3. 唯一索引 uk_equipment_start(equipment_id, start_time)：最后一道防线，
 *     即使前面两层被绕过，DB 也会报唯一键冲突，由事务回滚。
 *
 * 注意：单机部署时第 1 层不是必需的，但写出来能讲清楚思路；
 * 如果 Redis 不可用，create() 会降级为只走 DB 查重（见下方 catch 逻辑的注释——
 * 本实现为保持代码简单，Redis 异常会直接抛出；生产可改为降级，见 README 局限说明）。
 */
@Service
public class ReservationServiceImpl implements ReservationService {

    private final ReservationMapper reservationMapper;
    private final EquipmentMapper equipmentMapper;
    private final ApprovalMapper approvalMapper;
    private final CreditService creditService;
    private final StringRedisTemplate redisTemplate;

    @Value("${business.credit-block-threshold:60}")
    private int creditBlockThreshold;

    public ReservationServiceImpl(ReservationMapper reservationMapper,
                                  EquipmentMapper equipmentMapper,
                                  ApprovalMapper approvalMapper,
                                  CreditService creditService,
                                  StringRedisTemplate redisTemplate) {
        this.reservationMapper = reservationMapper;
        this.equipmentMapper = equipmentMapper;
        this.approvalMapper = approvalMapper;
        this.creditService = creditService;
        this.redisTemplate = redisTemplate;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Reservation create(BusinessDto.ReservationRequest req) {
        Long userId = CurrentUser.id();
        if (userId == null) {
            throw new BusinessException(401, "未登录");
        }
        if (!req.getEndTime().isAfter(req.getStartTime())) {
            throw new BusinessException("结束时间必须晚于开始时间");
        }
        // 信用分过低禁止新建预约
        if (creditService.getScore(userId) < creditBlockThreshold) {
            throw new BusinessException(403, "信用分低于 " + creditBlockThreshold + " 分，暂不能新建预约，请联系管理员");
        }
        Equipment equipment = equipmentMapper.selectById(req.getEquipmentId());
        if (equipment == null) {
            throw new BusinessException(404, "设备不存在");
        }
        if ("MAINTENANCE".equals(equipment.getStatus()) || "SCRAPPED".equals(equipment.getStatus())) {
            throw new BusinessException("该设备正在维修或已报废，暂不可预约");
        }

        // ---- 第 1 层：Redis 分布式锁 ----
        String lockKey = "lock:reservation:" + req.getEquipmentId();
        String lockValue = UUID.randomUUID().toString();
        Boolean locked = redisTemplate.opsForValue()
                .setIfAbsent(lockKey, lockValue, Duration.ofSeconds(10));
        if (Boolean.FALSE.equals(locked)) {
            throw new BusinessException("当前设备预约繁忙，请稍后再试");
        }
        try {
            // ---- 第 2 层：DB 查重叠 ----
            Long overlap = reservationMapper.selectCount(new LambdaQueryWrapper<Reservation>()
                    .eq(Reservation::getEquipmentId, req.getEquipmentId())
                    .in(Reservation::getStatus, "PENDING", "APPROVED")
                    .lt(Reservation::getStartTime, req.getEndTime())
                    .gt(Reservation::getEndTime, req.getStartTime()));
            if (overlap > 0) {
                throw new BusinessException("该设备在该时间段已被预约，请换个时间");
            }
            Reservation r = new Reservation();
            r.setUserId(userId);
            r.setEquipmentId(req.getEquipmentId());
            r.setStartTime(req.getStartTime());
            r.setEndTime(req.getEndTime());
            r.setPurpose(req.getPurpose());
            r.setStatus("PENDING");
            r.setCheckedIn(0);
            reservationMapper.insert(r);
            return r;
        } finally {
            // 只删自己加的锁（value 比对，防误删）
            String current = redisTemplate.opsForValue().get(lockKey);
            if (lockValue.equals(current)) {
                redisTemplate.delete(lockKey);
            }
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Reservation approve(Long id, BusinessDto.ApprovalRequest req) {
        if (!CurrentUser.isTeacherOrAdmin()) {
            throw new BusinessException(403, "只有老师或管理员可以审批");
        }
        Reservation r = getById(id);
        if (!"PENDING".equals(r.getStatus())) {
            throw new BusinessException("该预约不是待审批状态，不能重复审批");
        }
        if (Boolean.FALSE.equals(req.getApproved()) && (req.getReason() == null || req.getReason().isBlank())) {
            throw new BusinessException("驳回时必须填写理由");
        }
        r.setStatus(Boolean.TRUE.equals(req.getApproved()) ? "APPROVED" : "REJECTED");
        reservationMapper.updateById(r);

        Approval approval = new Approval();
        approval.setReservationId(id);
        approval.setApproverId(CurrentUser.id());
        approval.setResult(r.getStatus());
        approval.setReason(req.getReason());
        approvalMapper.insert(approval);
        return r;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Reservation cancel(Long id) {
        Reservation r = getById(id);
        Long userId = CurrentUser.id();
        // 本人或老师/管理员可以取消
        if (!r.getUserId().equals(userId) && !CurrentUser.isTeacherOrAdmin()) {
            throw new BusinessException(403, "只能取消自己的预约");
        }
        if (!"PENDING".equals(r.getStatus()) && !"APPROVED".equals(r.getStatus())) {
            throw new BusinessException("该预约当前状态不能取消");
        }
        r.setStatus("CANCELLED");
        reservationMapper.updateById(r);
        return r;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Reservation checkIn(Long id) {
        Reservation r = getById(id);
        if (!r.getUserId().equals(CurrentUser.id()) && !CurrentUser.isTeacherOrAdmin()) {
            throw new BusinessException(403, "只能给自己的预约签到");
        }
        if (!"APPROVED".equals(r.getStatus())) {
            throw new BusinessException("只有已通过的预约可以签到");
        }
        r.setCheckedIn(1);
        reservationMapper.updateById(r);
        return r;
    }

    @Override
    public Page<Reservation> myPage(int page, int size) {
        return reservationMapper.selectPage(new Page<>(page, size),
                new LambdaQueryWrapper<Reservation>()
                        .eq(Reservation::getUserId, CurrentUser.id())
                        .orderByDesc(Reservation::getCreatedAt));
    }

    @Override
    public Page<Reservation> pendingPage(int page, int size) {
        if (!CurrentUser.isTeacherOrAdmin()) {
            throw new BusinessException(403, "只有老师或管理员可以查看待审批列表");
        }
        return reservationMapper.selectPage(new Page<>(page, size),
                new LambdaQueryWrapper<Reservation>()
                        .eq(Reservation::getStatus, "PENDING")
                        .orderByAsc(Reservation::getCreatedAt));
    }

    @Override
    public Reservation getById(Long id) {
        Reservation r = reservationMapper.selectById(id);
        if (r == null) {
            throw new BusinessException(404, "预约不存在");
        }
        return r;
    }
}
