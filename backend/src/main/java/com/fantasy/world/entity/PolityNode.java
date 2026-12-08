package com.fantasy.world.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 政体节点（DAG 中的一个节点）
 *
 * <p>三类节点共用此结构，由 type 区分：组织形态 / 权力制度 / 议政制度。
 * preIds 为前置节点的 ID 数组（JSON 字符串），多条边构成发展路线。</p>
 */
@Data
@TableName("t_polity_node")
public class PolityNode {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 类型：ORGANIZATION_FORM / POWER_SYSTEM / COUNCIL_SYSTEM */
    private String type;

    /** 时代限制：阵营时代不低于该值才可选择 */
    private String era;

    /** 所需科技 ID 列表（JSON 数组字符串，NULL/空表示不限） */
    private String reqTechIds;

    /** 名称 */
    private String name;

    /** 说明 */
    private String description;

    /** 前置节点 ID 列表（JSON 数组字符串），构成 DAG 边 */
    private String preIds;

    /** 毁灭 */
    private Integer destruction;

    /** 融合 */
    private Integer fusion;

    /** 秩序（SQL 保留字，需转义） */
    @TableField("`order`")
    private Integer order;

    /** 理性 */
    private Integer reason;

    /** 自然 */
    private Integer nature;

    /** 选择限制·毁灭下限（NULL 不限） */
    private Integer minDestruction;

    /** 选择限制·融合下限（NULL 不限） */
    private Integer minFusion;

    /** 选择限制·秩序下限（NULL 不限） */
    private Integer minOrder;

    /** 选择限制·理性下限（NULL 不限） */
    private Integer minReason;

    /** 选择限制·自然下限（NULL 不限） */
    private Integer minNature;

    /** 创建时间 */
    private LocalDateTime createdAt;

    /** 更新时间 */
    private LocalDateTime updatedAt;

    /** 按索引取选择下限，null 表示不限：0 毁灭 / 1 融合 / 2 秩序 / 3 理性 / 4 自然 */
    public Integer minLimit(int index) {
        switch (index) {
            case 0: return minDestruction;
            case 1: return minFusion;
            case 2: return minOrder;
            case 3: return minReason;
            case 4: return minNature;
            default: return null;
        }
    }

    private static int nvl(Integer value) {
        return value == null ? 0 : value;
    }
}
