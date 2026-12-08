package com.fantasy.world.mapper;

import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/** 种族特性互斥关联数据访问层（双向存储） */
@Mapper
public interface RaceTraitExclusiveMapper {

    /** 删除某特性相关的全部互斥关系（两个方向） */
    @Delete("DELETE FROM t_race_trait_exclusive WHERE trait_id = #{traitId} OR exclusive_trait_id = #{traitId}")
    int deleteByTraitId(@Param("traitId") Long traitId);

    /** 查询给定特性集合各自互斥的特性ID（可能重复，业务层去重即可） */
    @Select({"<script>",
            "SELECT exclusive_trait_id FROM t_race_trait_exclusive WHERE trait_id IN ",
            "<foreach collection='traitIds' item='traitId' open='(' separator=',' close=')'>#{traitId}</foreach>",
            "</script>"})
    List<Long> selectExclusiveTraitIds(@Param("traitIds") List<Long> traitIds);

    @Insert("INSERT INTO t_race_trait_exclusive (trait_id, exclusive_trait_id) VALUES (#{traitId}, #{exclusiveId})")
    int insertPair(@Param("traitId") Long traitId, @Param("exclusiveId") Long exclusiveId);
}
