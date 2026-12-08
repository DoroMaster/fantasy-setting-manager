package com.fantasy.world.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.fantasy.world.entity.FaithValue;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 信仰价值观选择数据访问层
 */
@Mapper
public interface FaithValueMapper extends BaseMapper<FaithValue> {

    /** 重置某派系在指定轴上的选择 */
    @Delete("DELETE FROM t_faith_value WHERE sect_id = #{sectId} AND axis_id = #{axisId}")
    int deleteBySectAndAxis(@Param("sectId") Long sectId, @Param("axisId") Long axisId);

    /** 删除某派系的全部价值选择 */
    @Delete("DELETE FROM t_faith_value WHERE sect_id = #{sectId}")
    int deleteBySectId(@Param("sectId") Long sectId);

    /** 兼容：按旧信仰字段删除（迁移前数据使用） */
    @Delete("DELETE FROM t_faith_value WHERE faith_id = #{faithId}")
    int deleteByFaithId(@Param("faithId") Long faithId);

    /** 删除价值观轴时清理信仰选择 */
    @Delete("DELETE FROM t_faith_value WHERE axis_id = #{axisId}")
    int deleteByAxisId(@Param("axisId") Long axisId);
}
