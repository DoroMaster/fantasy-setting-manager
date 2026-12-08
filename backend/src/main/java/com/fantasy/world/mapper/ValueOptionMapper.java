package com.fantasy.world.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.fantasy.world.entity.ValueOption;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 价值观尺度数据访问层
 */
@Mapper
public interface ValueOptionMapper extends BaseMapper<ValueOption> {

    /** 按轴查询全部尺度，按展示顺序排列 */
    @Select("SELECT * FROM t_value_option WHERE axis_id = #{axisId} ORDER BY sort_order, id")
    List<ValueOption> selectByAxisId(@Param("axisId") Long axisId);

    /** 删除某条轴下的全部尺度 */
    @Delete("DELETE FROM t_value_option WHERE axis_id = #{axisId}")
    int deleteByAxisId(@Param("axisId") Long axisId);
}
