package com.fantasy.world.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.fantasy.world.entity.CultureValue;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 文化价值观选择数据访问层
 */
@Mapper
public interface CultureValueMapper extends BaseMapper<CultureValue> {

    /** 重置某文化在指定轴上的选择 */
    @Delete("DELETE FROM t_culture_value WHERE culture_id = #{cultureId} AND axis_id = #{axisId}")
    int deleteByCultureAndAxis(@Param("cultureId") Long cultureId, @Param("axisId") Long axisId);

    /** 删除某文化的全部价值选择 */
    @Delete("DELETE FROM t_culture_value WHERE culture_id = #{cultureId}")
    int deleteByCultureId(@Param("cultureId") Long cultureId);

    /** 删除价值观轴时清理文化选择 */
    @Delete("DELETE FROM t_culture_value WHERE axis_id = #{axisId}")
    int deleteByAxisId(@Param("axisId") Long axisId);

    /** 删除尺度时清理文化选择 */
    @Delete("DELETE FROM t_culture_value WHERE option_id = #{optionId}")
    int deleteByOptionId(@Param("optionId") Long optionId);
}
