package com.fantasy.world.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.fantasy.world.entity.FactionEquipment;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface FactionEquipmentMapper extends BaseMapper<FactionEquipment> {

    @Delete("DELETE FROM t_faction_equipment WHERE faction_id = #{factionId}")
    int deleteByFactionId(@Param("factionId") Long factionId);
}
