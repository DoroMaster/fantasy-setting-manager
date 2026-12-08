package com.fantasy.world.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.fantasy.world.entity.EquipmentType;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface EquipmentTypeMapper extends BaseMapper<EquipmentType> {

    @Select("SELECT COUNT(*) FROM t_equipment_type WHERE parent_id = #{parentId}")
    int countChildren(@Param("parentId") Long parentId);
}
