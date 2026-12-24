package com.lab.reservation.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.lab.reservation.entity.Approval;
import org.apache.ibatis.annotations.Mapper;

/** Approval Mapper：继承 BaseMapper 即有增删改查 + 分页，无需写 XML */
@Mapper
public interface ApprovalMapper extends BaseMapper<Approval> {
}
