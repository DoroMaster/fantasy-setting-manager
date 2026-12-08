package com.fantasy.world.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.fantasy.world.entity.FactionResource;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface FactionResourceMapper extends BaseMapper<FactionResource> {

    @Delete("DELETE FROM t_faction_resource WHERE faction_id = #{factionId}")
    int deleteByFactionId(@Param("factionId") Long factionId);
}
