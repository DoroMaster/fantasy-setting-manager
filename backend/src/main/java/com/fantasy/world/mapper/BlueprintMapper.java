package com.fantasy.world.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.fantasy.world.entity.Blueprint;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface BlueprintMapper extends BaseMapper<Blueprint> {

    /** 删除科技节点时，摘除图纸对该节点的解锁需求 */
    @Update("UPDATE t_blueprint SET unlock_type = NULL, unlock_node_id = NULL "
            + "WHERE unlock_type = 'TECH' AND unlock_node_id = #{nodeId}")
    int clearTechUnlock(@Param("nodeId") Long nodeId);

    /** 删除政体节点时，摘除图纸对该类型节点的解锁需求 */
    @Update("UPDATE t_blueprint SET unlock_type = NULL, unlock_node_id = NULL "
            + "WHERE unlock_type = #{unlockType} AND unlock_node_id = #{nodeId}")
    int clearPolityUnlock(@Param("unlockType") String unlockType, @Param("nodeId") Long nodeId);
}
