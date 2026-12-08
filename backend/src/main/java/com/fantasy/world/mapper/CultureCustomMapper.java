package com.fantasy.world.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.fantasy.world.entity.CultureCustom;
import org.apache.ibatis.annotations.Mapper;

/**
 * 全局习俗库数据访问层
 */
@Mapper
public interface CultureCustomMapper extends BaseMapper<CultureCustom> {
}
