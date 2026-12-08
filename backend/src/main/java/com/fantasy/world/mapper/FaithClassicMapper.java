package com.fantasy.world.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.fantasy.world.entity.FaithClassic;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

/**
 * 全局信仰经典库数据访问层
 */
@Mapper
public interface FaithClassicMapper extends BaseMapper<FaithClassic> {

    /** 整体更新（含置空字段；updateById 会忽略 null） */
    @Update("UPDATE t_faith_classic SET title = #{c.title}, category = #{c.category}, " +
            "author = #{c.author}, era = #{c.era}, language = #{c.language}, " +
            "summary = #{c.summary}, excerpt = #{c.excerpt}, sort_order = #{c.sortOrder} " +
            "WHERE id = #{c.id}")
    int updateFull(@Param("c") FaithClassic classic);
}
