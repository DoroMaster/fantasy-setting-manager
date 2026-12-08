package com.fantasy.world.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.fantasy.world.entity.HexCatalogSlot;
import org.apache.ibatis.annotations.Mapper;

/**
 * 世界地图目录槽位水位数据访问层。
 */
@Mapper
public interface HexCatalogSlotMapper extends BaseMapper<HexCatalogSlot> {
}
