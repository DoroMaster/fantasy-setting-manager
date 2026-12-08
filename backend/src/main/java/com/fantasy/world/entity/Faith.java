package com.fantasy.world.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 信仰（参考 CK3 宗教系统的 Faith）：保存基础设定与全局经典引用。
 *
 * <p>派系组织与价值观由从属于信仰的 {@link FaithSect} 持有；一个信仰可拥有多个派系。</p>
 */
@Data
@TableName("t_faith")
public class Faith {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 信仰代号，全局唯一 */
    private String code;

    /** 信仰名称 */
    private String name;

    /** 类型：MONOTHEISM / POLYTHEISM / PANTHEISM / ATHEISM / AGNOSTICISM / OTHER */
    private String faithType;

    /** 信仰简介 */
    private String description;

    /** 起源传说 */
    private String origin;

    /** 主要流行地区 */
    private String region;

    /** 圣徽与象征物 */
    private String symbol;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

    /** 详情回填：该信仰引用的经典 ID 列表（经典来自全局经典库） */
    @TableField(exist = false)
    private List<Long> classicIds;

    /** 详情回填：该信仰引用的经典完整信息（按引用顺序） */
    @TableField(exist = false)
    private List<FaithClassic> classics;

    /** 详情 / 列表回填：该信仰下的派系（列表含计数，详情含完整内容） */
    @TableField(exist = false)
    private List<FaithSect> sects;

    /** 列表回填：经典数量 */
    @TableField(exist = false)
    private Integer classicCount;

    /** 列表回填：派系数量 */
    @TableField(exist = false)
    private Integer sectCount;
}
