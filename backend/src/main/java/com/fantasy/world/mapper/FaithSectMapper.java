package com.fantasy.world.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.fantasy.world.entity.FaithSect;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface FaithSectMapper extends BaseMapper<FaithSect> {

    /** 全字段更新，允许把说明 / 起源等字段置空 */
    @Update("UPDATE t_faith_sect SET name = #{s.name}, description = #{s.description}, origin = #{s.origin}, " +
            "region = #{s.region}, symbol = #{s.symbol}, sort_order = #{s.sortOrder} WHERE id = #{s.id}")
    int updateFull(@Param("s") FaithSect sect);

    /** 清除同信仰其他派系的正统标记，保证一个信仰至多一个正统派系 */
    @Update("UPDATE t_faith_sect SET is_orthodox = 0 WHERE faith_id = #{faithId} AND id <> #{exceptId}")
    int clearOrthodox(@Param("faithId") Long faithId, @Param("exceptId") Long exceptId);

    /** 删除某信仰下的全部派系 */
    @org.apache.ibatis.annotations.Delete("DELETE FROM t_faith_sect WHERE faith_id = #{faithId}")
    int deleteByFaithId(@Param("faithId") Long faithId);
}
