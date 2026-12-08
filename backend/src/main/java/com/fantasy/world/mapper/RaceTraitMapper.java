package com.fantasy.world.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.fantasy.world.entity.RaceTrait;
import org.apache.ibatis.annotations.Mapper;

/** 种族特性数据访问层 */
@Mapper
public interface RaceTraitMapper extends BaseMapper<RaceTrait> {
}
