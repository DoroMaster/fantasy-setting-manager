package com.fantasy.world.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.fantasy.world.entity.FactionValue;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 阵营-价值观选择关联数据访问层
 */
@Mapper
public interface FactionValueMapper extends BaseMapper<FactionValue> {

    /** 重置某阵营的全部价值观选择 */
    @Delete("DELETE FROM t_faction_value WHERE faction_id = #{factionId}")
    int deleteByFactionId(@Param("factionId") Long factionId);

    /** 重置某阵营在指定价值观轴上的选择（用于逐轴即时保存） */
    @Delete({
            "<script>",
            "DELETE FROM t_faction_value WHERE faction_id = #{factionId} AND axis_id IN",
            "<foreach collection='axisIds' item='axisId' open='(' separator=',' close=')'>#{axisId}</foreach>",
            "</script>"
    })
    int deleteByFactionIdAndAxisIds(@Param("factionId") Long factionId, @Param("axisIds") List<Long> axisIds);

    /** 删除价值观轴时清理所有阵营对该轴的选择 */
    @Delete("DELETE FROM t_faction_value WHERE axis_id = #{axisId}")
    int deleteByAxisId(@Param("axisId") Long axisId);

    /** 删除尺度时清理所有阵营对该尺度的选择 */
    @Delete("DELETE FROM t_faction_value WHERE option_id = #{optionId}")
    int deleteByOptionId(@Param("optionId") Long optionId);
}
