package com.fantasy.world.mapper;

import com.fantasy.world.entity.FactionRaceRight;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/** 阵营-种族权利选择数据访问层（复合主键，全部自定义 SQL） */
@Mapper
public interface FactionRaceRightMapper {

    @Select("SELECT * FROM t_faction_race_right WHERE faction_id = #{factionId} AND race_id = #{raceId}")
    List<FactionRaceRight> selectByFactionAndRace(@Param("factionId") Long factionId, @Param("raceId") Long raceId);

    @Select("SELECT * FROM t_faction_race_right WHERE faction_id = #{factionId}")
    List<FactionRaceRight> selectByFactionId(@Param("factionId") Long factionId);

    @Delete("DELETE FROM t_faction_race_right WHERE faction_id = #{factionId} AND race_id = #{raceId}")
    int deleteByFactionAndRace(@Param("factionId") Long factionId, @Param("raceId") Long raceId);

    @Delete("DELETE FROM t_faction_race_right WHERE faction_id = #{factionId}")
    int deleteByFactionId(@Param("factionId") Long factionId);

    @Delete("DELETE FROM t_faction_race_right WHERE option_id = #{optionId}")
    int deleteByOptionId(@Param("optionId") Long optionId);

    @Insert("INSERT INTO t_faction_race_right (faction_id, race_id, right_id, option_id) "
            + "VALUES (#{factionId}, #{raceId}, #{rightId}, #{optionId})")
    int insert(FactionRaceRight link);
}
