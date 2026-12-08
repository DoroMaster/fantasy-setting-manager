package com.fantasy.world.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.fantasy.world.entity.FaithSectRelation;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

/** 派系关系数据访问 */
@Mapper
public interface FaithSectRelationMapper extends BaseMapper<FaithSectRelation> {

    /** 删除任一派系参与的全部关系 */
    @Delete("DELETE FROM t_faith_sect_relation WHERE sect_a_id = #{sectId} OR sect_b_id = #{sectId}")
    int deleteBySectId(@Param("sectId") Long sectId);

    /** 写入计算后的分歧度明细（不覆盖外交态度与备注） */
    @Update("UPDATE t_faith_sect_relation SET divergence = #{divergence}, "
            + "divergence_base = #{base}, orthodox_modifier = #{modifier}, "
            + "divergence_faith = #{faith}, divergence_classic = #{classic}, "
            + "divergence_external = #{external}, divergence_doctrine = #{doctrine}, "
            + "divergence_value = #{value} WHERE id = #{id}")
    int updateDivergence(@Param("id") Long id,
                         @Param("divergence") int divergence,
                         @Param("base") int base,
                         @Param("modifier") int modifier,
                         @Param("faith") int faith,
                         @Param("classic") int classic,
                         @Param("external") int external,
                         @Param("doctrine") int doctrine,
                         @Param("value") int value);

    /** 分歧度下降后不再满足异端条件时自动降级为冷漠 */
    @Update("UPDATE t_faith_sect_relation SET attitude = 'INDIFFERENT' "
            + "WHERE id = #{id} AND attitude = 'HERETICAL'")
    int clearHeresy(@Param("id") Long id);
}
