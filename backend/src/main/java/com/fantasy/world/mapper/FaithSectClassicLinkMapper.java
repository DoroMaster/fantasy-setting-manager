package com.fantasy.world.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.fantasy.world.entity.FaithSectClassicLink;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/** 派系认可经典引用关系数据访问层 */
@Mapper
public interface FaithSectClassicLinkMapper extends BaseMapper<FaithSectClassicLink> {

    /** 删除某派系的全部认可经典 */
    @Delete("DELETE FROM t_faith_sect_classic_link WHERE sect_id = #{sectId}")
    int deleteBySectId(@Param("sectId") Long sectId);

    /** 经典从全局库删除时，清理所有派系的引用 */
    @Delete("DELETE FROM t_faith_sect_classic_link WHERE classic_id = #{classicId}")
    int deleteByClassicId(@Param("classicId") Long classicId);
}
