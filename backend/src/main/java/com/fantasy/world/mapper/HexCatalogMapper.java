package com.fantasy.world.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.fantasy.world.entity.HexCatalogItem;
import org.apache.ibatis.annotations.Mapper;

/**
 * 世界地图目录数据访问层。
 */
@Mapper
public interface HexCatalogMapper extends BaseMapper<HexCatalogItem> {
}
