package com.fantasy.world.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.fantasy.world.entity.HexSettlement;
import org.apache.ibatis.annotations.Mapper;

/**
 * 定居点数据访问层
 */
@Mapper
public interface HexSettlementMapper extends BaseMapper<HexSettlement> {
}
