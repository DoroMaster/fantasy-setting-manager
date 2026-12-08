package com.fantasy.world.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.fantasy.world.entity.FaithDoctrineLink;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 信仰-派系组织关联数据访问层
 */
@Mapper
public interface FaithDoctrineLinkMapper extends BaseMapper<FaithDoctrineLink> {

    /** 重置某派系的全部派系组织关联 */
    @Delete("DELETE FROM t_faith_doctrine_link WHERE sect_id = #{sectId}")
    int deleteBySectId(@Param("sectId") Long sectId);

    /** 兼容：按旧信仰字段删除（迁移前数据使用） */
    @Delete("DELETE FROM t_faith_doctrine_link WHERE faith_id = #{faithId}")
    int deleteByFaithId(@Param("faithId") Long faithId);

    /** 删除派系组织时清理所有引用 */
    @Delete("DELETE FROM t_faith_doctrine_link WHERE doctrine_id = #{doctrineId}")
    int deleteByDoctrineId(@Param("doctrineId") Long doctrineId);
}
