package com.lab.reservation.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.lab.reservation.entity.CreditRecord;
import com.lab.reservation.entity.User;
import com.lab.reservation.exception.BusinessException;
import com.lab.reservation.mapper.CreditRecordMapper;
import com.lab.reservation.mapper.UserMapper;
import com.lab.reservation.service.CreditService;
import com.lab.reservation.util.CurrentUser;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CreditServiceImpl implements CreditService {

    private final UserMapper userMapper;
    private final CreditRecordMapper creditRecordMapper;

    public CreditServiceImpl(UserMapper userMapper, CreditRecordMapper creditRecordMapper) {
        this.userMapper = userMapper;
        this.creditRecordMapper = creditRecordMapper;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deduct(Long userId, int points, String reason, Long relatedId) {
        change(userId, -Math.abs(points), reason, relatedId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void add(Long userId, int points, String reason, Long relatedId) {
        change(userId, Math.abs(points), reason, relatedId);
    }

    /** 分数夹在 0-100 之间；每次变动都写一条 credit_records，方便查询和申诉 */
    private void change(Long userId, int delta, String reason, Long relatedId) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            return;
        }
        int score = user.getCreditScore() == null ? 100 : user.getCreditScore();
        score = Math.max(0, Math.min(100, score + delta));
        user.setCreditScore(score);
        userMapper.updateById(user);

        CreditRecord record = new CreditRecord();
        record.setUserId(userId);
        record.setChangeValue(delta);
        record.setReason(reason);
        record.setRelatedId(relatedId);
        creditRecordMapper.insert(record);
    }

    @Override
    public int getScore(Long userId) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException(404, "用户不存在");
        }
        return user.getCreditScore() == null ? 100 : user.getCreditScore();
    }

    @Override
    public Page<CreditRecord> myRecords(int page, int size) {
        return creditRecordMapper.selectPage(new Page<>(page, size),
                new LambdaQueryWrapper<CreditRecord>()
                        .eq(CreditRecord::getUserId, CurrentUser.id())
                        .orderByDesc(CreditRecord::getCreatedAt));
    }
}
