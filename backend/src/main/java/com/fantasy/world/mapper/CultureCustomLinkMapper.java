package com.fantasy.world.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.fantasy.world.entity.CultureCustomLink;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 文化与习俗库引用关系数据访问层
 */
@Mapper
public interface CultureCustomLinkMapper extends BaseMapper<CultureCustomLink> {

    /** 删除某文化的全部习俗引用 */
    @Delete("DELETE FROM t_culture_custom_link WHERE culture_id = #{cultureId}")
    int deleteByCultureId(@Param("cultureId") Long cultureId);

    /** 删除某条习俗在所有文化下的引用（习俗从库中删除时调用） */
    @Delete("DELETE FROM t_culture_custom_link WHERE custom_id = #{customId}")
    int deleteByCustomId(@Param("customId") Long customId);
}
