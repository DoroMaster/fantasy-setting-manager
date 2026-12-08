package com.fantasy.world.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 科技树节点（DAG 中的一个节点）
 *
 * <p>五项产出各为 0~10 的整数，不要求合计为固定值；会叠加到阵营的基础理念上形成「有效理念」。
 * 每项 minXxx 为选择该科技时阵营有效理念必须达到的下限，null 表示不限；不设上限，五项下限合计也不设限制。
 * era 为时代限制，研发时阵营时代须不低于节点时代。</p>
 */
@Data
@TableName("t_tech_node")
public class TechNode {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 所属科技树标签卡 ID */
    private Long treeId;

    /** 时代限制（Era 编码）：TRIBE / CITY_STATE / EMPIRE / INDUSTRIAL / REALM */
    private String era;

    /** 所属科技树标签卡名称（仅展示用，不落库） */
    @TableField(exist = false)
    private String treeName;

    /** 科技名称 */
    private String name;

    /** 科技说明 */
    private String description;

    /** 前置科技 ID 列表（JSON 数组字符串），构成 DAG 边 */
    private String preIds;

    /** 产出·毁灭 */
    private Integer destruction;

    /** 产出·融合 */
    private Integer fusion;

    /** 产出·秩序（SQL 保留字，需转义） */
    @TableField("`order`")
    private Integer order;

    /** 产出·理性 */
    private Integer reason;

    /** 产出·自然 */
    private Integer nature;

    /** 选择限制·毁灭下限 */
    private Integer minDestruction;

    /** 选择限制·融合下限 */
    private Integer minFusion;

    /** 选择限制·秩序下限 */
    private Integer minOrder;

    /** 选择限制·理性下限 */
    private Integer minReason;

    /** 选择限制·自然下限 */
    private Integer minNature;

    /** 创建时间 */
    private LocalDateTime createdAt;

    /** 更新时间 */
    private LocalDateTime updatedAt;

    /** 按索引取产出值：0 毁灭 / 1 融合 / 2 秩序 / 3 理性 / 4 自然 */
    public int effect(int index) {
        switch (index) {
            case 0: return nvl(destruction);
            case 1: return nvl(fusion);
            case 2: return nvl(order);
            case 3: return nvl(reason);
            case 4: return nvl(nature);
            default: return 0;
        }
    }

    /** 按索引取选择下限，null 表示不限 */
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
