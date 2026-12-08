package com.fantasy.world.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.fantasy.world.entity.DiplomacyMatrix;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/** 外交影响表单元格数据访问 */
@Mapper
public interface DiplomacyMatrixMapper extends BaseMapper<DiplomacyMatrix> {

    /** 删除某个姿态下的整套影响表 */
    @Delete("DELETE FROM t_diplomacy_matrix WHERE stance_id = #{stanceId}")
    int deleteByStanceId(@Param("stanceId") Long stanceId);

    /** 删除某种态度在所有姿态下的行 */
    @Delete("DELETE FROM t_diplomacy_matrix WHERE attitude_id = #{attitudeId}")
    int deleteByAttitudeId(@Param("attitudeId") Long attitudeId);
}
