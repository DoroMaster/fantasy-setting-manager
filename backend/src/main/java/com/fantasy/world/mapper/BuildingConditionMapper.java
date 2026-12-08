package com.fantasy.world.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.fantasy.world.entity.BuildingCondition;
import org.apache.ibatis.annotations.Mapper;

/** 建筑解锁条件数据访问层 */
@Mapper
public interface BuildingConditionMapper extends BaseMapper<BuildingCondition> {
}
