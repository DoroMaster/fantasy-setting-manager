package com.fantasy.world.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.fantasy.world.entity.FaithSectTrait;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/** 派系美德与罪恶引用关系数据访问层 */
@Mapper
public interface FaithSectTraitMapper extends BaseMapper<FaithSectTrait> {

    /** 删除某派系的全部美德与罪恶 */
    @Delete("DELETE FROM t_faith_sect_trait WHERE sect_id = #{sectId}")
    int deleteBySectId(@Param("sectId") Long sectId);

    /** 角色特质从全局库删除时，清理所有派系的引用 */
    @Delete("DELETE FROM t_faith_sect_trait WHERE trait_id = #{traitId}")
    int deleteByTraitId(@Param("traitId") Long traitId);
}
