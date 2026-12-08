package com.fantasy.world.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 文化引用关系：某阵营采用该文化的程度与说明
 */
@Data
@TableName("t_culture_reference")
public class CultureReference {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long cultureId;

    private Long factionId;

    /** 派生规模：MAIN 主流 / PARTIAL 其他（由占比与父子层级计算，用户不直接设置） */
    private String referenceLevel;

    /** 文化占比（0~100），同一阵营合计必须为 100 */
    private Integer ratio;

    /** 阵营态度：OFFICIAL 官方 / RECOGNIZED 认可 / TOLERATED 容忍 / OPPOSED 反对 */
    private String attitude;

    /** 说明 */
    private String note;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
