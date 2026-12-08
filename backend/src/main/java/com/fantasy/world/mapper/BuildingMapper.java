package com.fantasy.world.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.fantasy.world.entity.Building;
import org.apache.ibatis.annotations.Mapper;

/** 建筑全局库数据访问层 */
@Mapper
public interface BuildingMapper extends BaseMapper<Building> {
}
