package com.fantasy.world.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.fantasy.world.entity.Faction;
import org.apache.ibatis.annotations.Mapper;

/**
 * 阵营数据访问层。
 *
 * <p>官方文化收拢为 t_culture_reference.attitude = 'OFFICIAL'，官方信仰收拢为
 * t_faction_faith.attitude = 'STATE'，均由各自的引用表维护；历史列不再由应用层读写。</p>
 */
@Mapper
public interface FactionMapper extends BaseMapper<Faction> {
}
