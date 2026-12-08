package com.fantasy.world.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.fantasy.world.entity.AllianceMember;
import org.apache.ibatis.annotations.Mapper;

/** 联盟成员数据访问 */
@Mapper
public interface AllianceMemberMapper extends BaseMapper<AllianceMember> {
}
