package com.fantasy.world.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 联盟价值观：每个联盟在一条可用价值观轴上选择一档尺度。
 *
 * <p>可选范围由通用轴与联盟已采用目的对应的「联盟目的特有」轴组成；
 * 选择仅用于展示，不参与团结度与理念加成计算。</p>
 */
@Data
@TableName("t_alliance_value_selection")
public class AllianceValueSelection {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 联盟ID */
    private Long allianceId;

    /** 价值观轴ID */
    private Long axisId;

    /** 所选尺度ID */
    private Long optionId;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
