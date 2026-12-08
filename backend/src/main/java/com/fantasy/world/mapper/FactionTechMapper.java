package com.fantasy.world.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.fantasy.world.entity.FactionTech;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 阵营-科技关联数据访问层
 */
@Mapper
public interface FactionTechMapper extends BaseMapper<FactionTech> {

    /** 重置某阵营的科技选择 */
    @Delete("DELETE FROM t_faction_tech WHERE faction_id = #{factionId}")
    int deleteByFactionId(@Param("factionId") Long factionId);

    /** 删除科技节点时清理所有阵营的该科技引用 */
    @Delete("DELETE FROM t_faction_tech WHERE tech_id = #{techId}")
    int deleteByTechId(@Param("techId") Long techId);
}
