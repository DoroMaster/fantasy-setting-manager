package com.fantasy.world.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.fantasy.world.entity.FactionRace;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

/** 阵营-种族关联数据访问层 */
@Mapper
public interface FactionRaceMapper extends BaseMapper<FactionRace> {

    @Select("SELECT * FROM t_faction_race WHERE faction_id = #{factionId} ORDER BY role, ratio DESC, id")
    List<FactionRace> selectByFactionId(@Param("factionId") Long factionId);

    @Delete("DELETE FROM t_faction_race WHERE faction_id = #{factionId}")
    int deleteByFactionId(@Param("factionId") Long factionId);

    /** 统计某阵营指定角色的种族数量 */
    @Select("SELECT COUNT(*) FROM t_faction_race WHERE faction_id = #{factionId} AND role = #{role}")
    int countByFactionAndRole(@Param("factionId") Long factionId, @Param("role") String role);

    /** 解除某阵营的主体种族角色（保留记录，改由新主体接管） */
    @Update("UPDATE t_faction_race SET role = 'MINORITY' WHERE faction_id = #{factionId} AND role = 'MAIN'")
    int demoteMain(@Param("factionId") Long factionId);
}
