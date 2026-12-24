package com.lab.reservation.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.lab.reservation.entity.User;
import org.apache.ibatis.annotations.Mapper;

/** User Mapper：继承 BaseMapper 即有增删改查 + 分页，无需写 XML */
@Mapper
public interface UserMapper extends BaseMapper<User> {
}
