package com.fantasy.world.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.fantasy.world.entity.ValueAxis;
import org.apache.ibatis.annotations.Mapper;

/**
 * 价值观轴数据访问层
 */
@Mapper
public interface ValueAxisMapper extends BaseMapper<ValueAxis> {
}
