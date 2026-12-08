package com.fantasy.world.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.fantasy.world.entity.TechNode;
import org.apache.ibatis.annotations.Mapper;

/**
 * 科技节点数据访问层
 */
@Mapper
public interface TechNodeMapper extends BaseMapper<TechNode> {
}
