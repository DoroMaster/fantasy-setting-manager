package com.fantasy.world.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.fantasy.world.entity.FactionUnit;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface FactionUnitMapper extends BaseMapper<FactionUnit> {

    @Delete("DELETE FROM t_faction_unit WHERE faction_id = #{factionId}")
    int deleteByFactionId(@Param("factionId") Long factionId);
}
