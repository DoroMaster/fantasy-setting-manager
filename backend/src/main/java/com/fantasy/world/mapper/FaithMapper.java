package com.fantasy.world.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.fantasy.world.entity.Faith;
import org.apache.ibatis.annotations.Mapper;

/**
 * 信仰数据访问层
 */
@Mapper
public interface FaithMapper extends BaseMapper<Faith> {
}
