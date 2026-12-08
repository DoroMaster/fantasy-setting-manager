package com.fantasy.world.mapper;

import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/** 种族-特性关联数据访问层（复合主键，全部使用自定义 SQL） */
@Mapper
public interface RaceTraitLinkMapper {

    @Delete("DELETE FROM t_race_trait_link WHERE race_id = #{raceId}")
    int deleteByRaceId(@Param("raceId") Long raceId);

    @Delete("DELETE FROM t_race_trait_link WHERE trait_id = #{traitId}")
    int deleteByTraitId(@Param("traitId") Long traitId);

    @Select("SELECT trait_id FROM t_race_trait_link WHERE race_id = #{raceId} ORDER BY trait_id")
    List<Long> selectTraitIdsByRaceId(@Param("raceId") Long raceId);

    @Select("SELECT DISTINCT race_id FROM t_race_trait_link WHERE trait_id = #{traitId}")
    List<Long> selectRaceIdsByTraitId(@Param("traitId") Long traitId);

    @Insert({"<script>",
            "INSERT INTO t_race_trait_link (race_id, trait_id) VALUES ",
            "<foreach collection='traitIds' item='traitId' separator=','>(#{raceId}, #{traitId})</foreach>",
            "</script>"})
    int insertBatch(@Param("raceId") Long raceId, @Param("traitIds") List<Long> traitIds);

    /** 统计 raceId 与给定特性集合的交集数量（用于亚种保留主种族特性校验） */
    @Select({"<script>",
            "SELECT COUNT(*) FROM t_race_trait_link WHERE race_id = #{raceId} AND trait_id IN ",
            "<foreach collection='traitIds' item='traitId' open='(' separator=',' close=')'>#{traitId}</foreach>",
            "</script>"})
    int countIntersection(@Param("raceId") Long raceId, @Param("traitIds") List<Long> traitIds);
}
