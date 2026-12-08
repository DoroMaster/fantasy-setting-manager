package com.fantasy.world.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.fantasy.world.entity.FactionDiplomacyAction;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/** 阵营外交互动记录数据访问 */
@Mapper
public interface FactionDiplomacyActionMapper extends BaseMapper<FactionDiplomacyAction> {

    /** 删除阵营发起或收到的全部互动记录 */
    @Delete("DELETE FROM t_faction_diplomacy_action WHERE faction_id = #{factionId} OR target_faction_id = #{factionId}")
    int deleteByFactionId(@Param("factionId") Long factionId);

    /** 成组删除两个阵营之间的互动记录 */
    @Delete("DELETE FROM t_faction_diplomacy_action WHERE "
            + "(faction_id = #{a} AND target_faction_id = #{b}) "
            + "OR (faction_id = #{b} AND target_faction_id = #{a})")
    int deleteByPair(@Param("a") Long a, @Param("b") Long b);
}
