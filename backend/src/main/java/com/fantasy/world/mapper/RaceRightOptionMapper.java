package com.fantasy.world.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.fantasy.world.entity.RaceRightOption;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/** 种族权利档位数据访问层 */
@Mapper
public interface RaceRightOptionMapper extends BaseMapper<RaceRightOption> {

    @Select("SELECT * FROM t_race_right_option WHERE right_id = #{rightId} ORDER BY sort_order, id")
    List<RaceRightOption> selectByRightId(@Param("rightId") Long rightId);

    @Delete("DELETE FROM t_race_right_option WHERE right_id = #{rightId}")
    int deleteByRightId(@Param("rightId") Long rightId);

    /** 查询解锁指定权利的所有选项（用于禁止自解锁成环等校验） */
    @Select("SELECT * FROM t_race_right_option")
    List<RaceRightOption> selectAllOptions();
}
