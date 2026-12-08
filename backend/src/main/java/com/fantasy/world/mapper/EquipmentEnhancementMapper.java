package com.fantasy.world.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.fantasy.world.entity.EquipmentEnhancement;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface EquipmentEnhancementMapper extends BaseMapper<EquipmentEnhancement> {

    /** 删除科技节点时，摘除装备强化对该节点的解锁需求 */
    @Update("UPDATE t_equipment_enhancement SET unlock_type = NULL, unlock_node_id = NULL "
            + "WHERE unlock_type = 'TECH' AND unlock_node_id = #{nodeId}")
    int clearTechUnlock(@Param("nodeId") Long nodeId);
}
