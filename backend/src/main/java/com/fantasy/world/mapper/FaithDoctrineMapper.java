package com.fantasy.world.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.fantasy.world.entity.FaithDoctrine;
import org.apache.ibatis.annotations.Mapper;

/**
 * 派系组织库数据访问层
 */
@Mapper
public interface FaithDoctrineMapper extends BaseMapper<FaithDoctrine> {
}
