package com.fantasy.world.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.fantasy.world.entity.FaithClassicIdeal;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 信仰经典与理念引用关系数据访问层
 */
@Mapper
public interface FaithClassicIdealMapper extends BaseMapper<FaithClassicIdeal> {

    /** 删除某部经典包含的全部理念 */
    @Delete("DELETE FROM t_faith_classic_ideal WHERE classic_id = #{classicId}")
    int deleteByClassicId(@Param("classicId") Long classicId);

    /** 删除某个理念在所有经典下的引用（理念从库中删除时调用） */
    @Delete("DELETE FROM t_faith_classic_ideal WHERE ideal_id = #{idealId}")
    int deleteByIdealId(@Param("idealId") Long idealId);
}
