package com.fantasy.world.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.fantasy.world.entity.Culture;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/**
 * 文化主表数据访问层
 */
@Mapper
public interface CultureMapper extends BaseMapper<Culture> {

    /** 统计直接以指定文化为主文化的亚文化数量（用于删除保护） */
    @Select("SELECT COUNT(*) FROM t_culture WHERE parent_id = #{parentId}")
    int countChildren(@Param("parentId") Long parentId);
}
