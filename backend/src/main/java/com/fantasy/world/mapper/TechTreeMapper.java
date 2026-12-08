package com.fantasy.world.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.fantasy.world.entity.TechTree;
import org.apache.ibatis.annotations.Mapper;

/**
 * 科技树标签卡数据访问层
 */
@Mapper
public interface TechTreeMapper extends BaseMapper<TechTree> {
}
