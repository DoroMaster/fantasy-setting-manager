package com.fantasy.world.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.fantasy.world.entity.DiplomacyActionMatrix;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/** 外交互动表单元格数据访问 */
@Mapper
public interface DiplomacyActionMatrixMapper extends BaseMapper<DiplomacyActionMatrix> {

    /** 删除某个姿态下的整套互动表 */
    @Delete("DELETE FROM t_diplomacy_action_matrix WHERE stance_id = #{stanceId}")
    int deleteByStanceId(@Param("stanceId") Long stanceId);

    /** 删除某种态度在所有姿态下的行 */
    @Delete("DELETE FROM t_diplomacy_action_matrix WHERE attitude_id = #{attitudeId}")
    int deleteByAttitudeId(@Param("attitudeId") Long attitudeId);

    /** 删除某项互动在所有姿态与态度下的列（互动库为固定只读，保留备用） */
    @Delete("DELETE FROM t_diplomacy_action_matrix WHERE action_id = #{actionId}")
    int deleteByActionId(@Param("actionId") Long actionId);
}
