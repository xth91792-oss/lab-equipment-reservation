package com.lab.reservation.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.lab.reservation.dto.BusinessDto;
import com.lab.reservation.entity.Consumable;
import com.lab.reservation.entity.ConsumableRecord;
import com.lab.reservation.exception.BusinessException;
import com.lab.reservation.mapper.ConsumableMapper;
import com.lab.reservation.mapper.ConsumableRecordMapper;
import com.lab.reservation.service.ConsumableService;
import com.lab.reservation.util.CurrentUser;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;

@Service
public class ConsumableServiceImpl implements ConsumableService {

    private final ConsumableMapper consumableMapper;
    private final ConsumableRecordMapper recordMapper;

    public ConsumableServiceImpl(ConsumableMapper consumableMapper,
                                 ConsumableRecordMapper recordMapper) {
        this.consumableMapper = consumableMapper;
        this.recordMapper = recordMapper;
    }

    @Override
    public Page<Consumable> page(int page, int size, Long labId, String keyword) {
        LambdaQueryWrapper<Consumable> qw = new LambdaQueryWrapper<>();
        qw.eq(labId != null, Consumable::getLabId, labId)
          .like(StringUtils.hasText(keyword), Consumable::getName, keyword)
          .orderByDesc(Consumable::getCreatedAt);
        return consumableMapper.selectPage(new Page<>(page, size), qw);
    }

    @Override
    public List<Consumable> lowStockList() {
        // stock <= low_threshold 的耗材（SQL 里无法直接列间比较，用 wrapper 的 apply）
        return consumableMapper.selectList(new LambdaQueryWrapper<Consumable>()
                .apply("stock <= low_threshold")
                .orderByAsc(Consumable::getStock));
    }

    @Override
    public Consumable create(BusinessDto.ConsumableRequest req) {
        if (!CurrentUser.isTeacherOrAdmin()) {
            throw new BusinessException(403, "只有老师或管理员可以新增耗材");
        }
        Consumable c = new Consumable();
        c.setName(req.getName());
        c.setUnit(req.getUnit() == null ? "个" : req.getUnit());
        c.setStock(req.getStock() == null ? 0 : req.getStock());
        c.setLowThreshold(req.getLowThreshold() == null ? 10 : req.getLowThreshold());
        c.setLabId(req.getLabId());
        consumableMapper.insert(c);
        return c;
    }

    @Override
    public Consumable restock(Long id, BusinessDto.ConsumableRestockRequest req) {
        if (!CurrentUser.isTeacherOrAdmin()) {
            throw new BusinessException(403, "只有老师或管理员可以补充耗材");
        }
        Consumable c = consumableMapper.selectById(id);
        if (c == null) {
            throw new BusinessException(404, "耗材不存在");
        }
        int updated = consumableMapper.update(null, new LambdaUpdateWrapper<Consumable>()
                .eq(Consumable::getId, id)
                .setSql("stock = stock + " + req.getQuantity()));
        if (updated == 0) {
            throw new BusinessException("补充库存失败");
        }
        return consumableMapper.selectById(id);
    }

    /**
     * 领用：防超发的关键在条件更新——
     * UPDATE consumables SET stock = stock - ? WHERE id = ? AND stock >= ?
     * update 返回 0 说明库存不足（或已被别人领完），直接报错回滚。
     * 先查后减（select 再 update）在并发下会超发，不要那样写。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public ConsumableRecord issue(BusinessDto.ConsumableIssueRequest req) {
        Consumable c = consumableMapper.selectById(req.getConsumableId());
        if (c == null) {
            throw new BusinessException(404, "耗材不存在");
        }
        int updated = consumableMapper.update(null, new LambdaUpdateWrapper<Consumable>()
                .eq(Consumable::getId, req.getConsumableId())
                .ge(Consumable::getStock, req.getQuantity())
                .setSql("stock = stock - " + req.getQuantity()));
        if (updated == 0) {
            throw new BusinessException("库存不足，领用失败");
        }
        ConsumableRecord record = new ConsumableRecord();
        record.setConsumableId(req.getConsumableId());
        record.setUserId(CurrentUser.id());
        record.setQuantity(req.getQuantity());
        record.setPurpose(req.getPurpose());
        recordMapper.insert(record);
        return record;
    }

    @Override
    public Page<ConsumableRecord> myRecords(int page, int size) {
        return recordMapper.selectPage(new Page<>(page, size),
                new LambdaQueryWrapper<ConsumableRecord>()
                        .eq(ConsumableRecord::getUserId, CurrentUser.id())
                        .orderByDesc(ConsumableRecord::getCreatedAt));
    }
}
