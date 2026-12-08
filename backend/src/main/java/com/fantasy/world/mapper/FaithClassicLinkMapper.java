package com.fantasy.world.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.fantasy.world.entity.FaithClassicLink;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 信仰与经典库引用关系数据访问层
 */
@Mapper
public interface FaithClassicLinkMapper extends BaseMapper<FaithClassicLink> {

    /** 删除某信仰的全部经典引用 */
    @Delete("DELETE FROM t_faith_classic_link WHERE faith_id = #{faithId}")
    int deleteByFaithId(@Param("faithId") Long faithId);

    /** 删除某条经典在所有信仰下的引用（经典从库中删除时调用） */
    @Delete("DELETE FROM t_faith_classic_link WHERE classic_id = #{classicId}")
    int deleteByClassicId(@Param("classicId") Long classicId);
}
