package com.lab.reservation.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.lab.reservation.entity.Equipment;
import org.apache.ibatis.annotations.Mapper;

/** Equipment Mapper：继承 BaseMapper 即有增删改查 + 分页，无需写 XML */
@Mapper
public interface EquipmentMapper extends BaseMapper<Equipment> {
}
