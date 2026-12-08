package com.fantasy.world.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.fantasy.world.entity.PolityNode;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

/**
 * 政体节点数据访问层
 */
@Mapper
public interface PolityNodeMapper extends BaseMapper<PolityNode> {

    /** 删除节点时清空阵营对该节点的引用（文本字段保留，兼容旧数据） */
    @Update("UPDATE t_faction SET organization_form_id = NULL WHERE organization_form_id = #{id}")
    int clearOrganizationFormRef(@Param("id") Long id);

    @Update("UPDATE t_faction SET power_system_id = NULL WHERE power_system_id = #{id}")
    int clearPowerSystemRef(@Param("id") Long id);

    @Update("UPDATE t_faction SET council_system_id = NULL WHERE council_system_id = #{id}")
    int clearCouncilSystemRef(@Param("id") Long id);
}
