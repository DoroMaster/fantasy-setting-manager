package com.fantasy.world.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.fantasy.world.entity.HexWorld;
import org.apache.ibatis.annotations.Mapper;

/**
 * 六边形世界数据访问层
 */
@Mapper
public interface HexWorldMapper extends BaseMapper<HexWorld> {
}
