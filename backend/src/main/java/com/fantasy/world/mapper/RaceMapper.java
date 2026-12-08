package com.fantasy.world.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.fantasy.world.entity.Race;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/** 种族数据访问层 */
@Mapper
public interface RaceMapper extends BaseMapper<Race> {

    /** 统计以指定种族为主种族的亚种数量（用于删除保护） */
    @Select("SELECT COUNT(*) FROM t_race WHERE parent_id = #{parentId}")
    int countChildren(@Param("parentId") Long parentId);
}
