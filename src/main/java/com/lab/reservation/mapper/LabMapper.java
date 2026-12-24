package com.lab.reservation.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.lab.reservation.entity.Lab;
import org.apache.ibatis.annotations.Mapper;

/** Lab Mapper：继承 BaseMapper 即有增删改查 + 分页，无需写 XML */
@Mapper
public interface LabMapper extends BaseMapper<Lab> {
}
