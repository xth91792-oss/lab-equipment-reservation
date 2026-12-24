package com.lab.reservation.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.lab.reservation.entity.CreditRecord;

public interface CreditService {
    /** 扣分（爽约等），同时写 credit_records 留痕；分数最低为 0 */
    void deduct(Long userId, int points, String reason, Long relatedId);
    /** 加分（信用恢复等），最高不超过 100 */
    void add(Long userId, int points, String reason, Long relatedId);
    int getScore(Long userId);
    Page<CreditRecord> myRecords(int page, int size);
}
