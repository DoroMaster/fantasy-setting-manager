package com.fantasy.world.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.fantasy.world.entity.DiplomacyImpact;
import org.apache.ibatis.annotations.Mapper;

/** 外交影响（固定触发条件）数据访问 */
@Mapper
public interface DiplomacyImpactMapper extends BaseMapper<DiplomacyImpact> {
}
