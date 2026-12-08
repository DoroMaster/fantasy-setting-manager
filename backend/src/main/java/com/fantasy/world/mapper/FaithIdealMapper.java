package com.fantasy.world.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.fantasy.world.entity.FaithIdeal;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

/**
 * 全局信仰理念库数据访问层
 */
@Mapper
public interface FaithIdealMapper extends BaseMapper<FaithIdeal> {

    /** 整体更新（含置空字段；updateById 会忽略 null） */
    @Update("UPDATE t_faith_ideal SET code = #{i.code}, category = #{i.category}, name = #{i.name}, " +
            "description = #{i.description}, effects = #{i.effects}, " +
            "destruction = #{i.destruction}, fusion = #{i.fusion}, `order` = #{i.order}, " +
            "reason = #{i.reason}, nature = #{i.nature}, sort_order = #{i.sortOrder} " +
            "WHERE id = #{i.id}")
    int updateFull(@Param("i") FaithIdeal ideal);
}
