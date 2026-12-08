package com.fantasy.world.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.fantasy.world.entity.FactionFaithReference;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 阵营信仰引用数据访问层
 */
@Mapper
public interface FactionFaithMapper extends BaseMapper<FactionFaithReference> {

    /** 重写阵营信仰配置时先清空 */
    @Delete("DELETE FROM t_faction_faith WHERE faction_id = #{factionId}")
    int deleteByFactionId(@Param("factionId") Long factionId);

    /** 删除信仰时清理所有阵营引用 */
    @Delete("DELETE FROM t_faction_faith WHERE faith_id = #{faithId}")
    int deleteByFaithId(@Param("faithId") Long faithId);

    /** 删除派系时清理所有阵营引用 */
    @Delete("DELETE FROM t_faction_faith WHERE sect_id = #{sectId}")
    int deleteBySectId(@Param("sectId") Long sectId);
}
