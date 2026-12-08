package com.fantasy.world.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.fantasy.world.entity.CultureReference;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 文化引用关系数据访问层
 */
@Mapper
public interface CultureReferenceMapper extends BaseMapper<CultureReference> {

    @Delete("DELETE FROM t_culture_reference WHERE culture_id = #{cultureId}")
    int deleteByCultureId(@Param("cultureId") Long cultureId);

    @Delete("DELETE FROM t_culture_reference WHERE faction_id = #{factionId}")
    int deleteByFactionId(@Param("factionId") Long factionId);
}
