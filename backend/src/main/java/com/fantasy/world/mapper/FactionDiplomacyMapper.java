package com.fantasy.world.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.fantasy.world.entity.FactionDiplomacy;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

/** 阵营外交关系数据访问 */
@Mapper
public interface FactionDiplomacyMapper extends BaseMapper<FactionDiplomacy> {

    /** 删除阵营参与的全部外交关系（含双向记录） */
    @Delete("DELETE FROM t_faction_diplomacy WHERE faction_id = #{factionId} OR target_faction_id = #{factionId}")
    int deleteByFactionId(@Param("factionId") Long factionId);

    /** 成组删除两个阵营之间的正反向关系 */
    @Delete("DELETE FROM t_faction_diplomacy WHERE "
            + "(faction_id = #{a} AND target_faction_id = #{b}) "
            + "OR (faction_id = #{b} AND target_faction_id = #{a})")
    int deleteByPair(@Param("a") Long a, @Param("b") Long b);

    /** 清空已删除态度在关系中的引用 */
    @Update("UPDATE t_faction_diplomacy SET attitude_id = NULL WHERE attitude_id = #{attitudeId}")
    int clearAttitude(@Param("attitudeId") Long attitudeId);

    /** 回写实时计算出的评价 */
    @Update("UPDATE t_faction_diplomacy SET evaluation = #{evaluation} WHERE id = #{id}")
    int updateEvaluation(@Param("id") Long id, @Param("evaluation") int evaluation);
}
