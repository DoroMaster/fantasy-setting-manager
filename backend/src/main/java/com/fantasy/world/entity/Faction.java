package com.fantasy.world.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 阵营实体
 *
 * <p>包含政体（组织形态 / 权力制度 / 议政制度）、五大社会理念（毁灭 / 融合 / 秩序 / 理性 / 自然）
 * 与价值观选择。五项有效理念 = 政体节点贡献 + 科技产出 + 价值观增减 + 联盟目的加成，社会发展度为五项有效理念之和，
 * 属于计算属性，不落库。由于每条价值观尺度的五项增减合计为 0，价值观只重新分配倾向；
 * 表中的五项基础理念字段为历史遗留数据，保留兼容但不再参与计算。</p>
 */
@Data
@TableName("t_faction")
public class Faction {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 阵营名称 */
    private String name;

    /** 阵营简介 */
    private String description;

    // ---------------- 政体 ----------------

    /** 组织形态 */
    private String organizationForm;

    /** 权力制度 */
    private String powerSystem;

    /** 议政制度 */
    private String councilSystem;

    /** 引用的组织形态节点ID（来自政体模块） */
    private Long organizationFormId;

    /** 引用的权力制度节点ID（来自政体模块） */
    private Long powerSystemId;

    /** 引用的议政制度节点ID（来自政体模块） */
    private Long councilSystemId;

    // ---------------- 社会发展 · 五大社会理念 ----------------

    /** 毁灭 */
    private Integer destruction;

    /** 融合 */
    private Integer fusion;

    /** 秩序（字段 order 为 SQL 保留字，需转义） */
    @TableField("`order`")
    private Integer order;

    /** 理性 */
    private Integer reason;

    /** 自然 */
    private Integer nature;

    /** 直录社会发展度：关闭社会理念时使用，开启时保留但不参与计算 */
    private Integer manualSocialDevelopment;

    /** 社会发展度 = 政体贡献 + 科技加成 + 价值观增减之和（计算属性，不落库） */
    @TableField(exist = false)
    private Integer socialDevelopment;

    // ---------------- 政体贡献（计算属性，不落库） ----------------

    /** 政体贡献·毁灭 */
    @TableField(exist = false)
    private Integer polityDestruction;

    /** 政体贡献·融合 */
    @TableField(exist = false)
    private Integer polityFusion;

    /** 政体贡献·秩序 */
    @TableField(exist = false)
    private Integer polityOrder;

    /** 政体贡献·理性 */
    @TableField(exist = false)
    private Integer polityReason;

    /** 政体贡献·自然 */
    @TableField(exist = false)
    private Integer polityNature;

    // ---------------- 科技树加成（计算属性，不落库） ----------------

    /** 已研发科技 ID 列表 */
    @TableField(exist = false)
    private java.util.List<Long> techIds;

    /** 科技加成·毁灭 */
    @TableField(exist = false)
    private Integer techDestruction;

    /** 科技加成·融合 */
    @TableField(exist = false)
    private Integer techFusion;

    /** 科技加成·秩序 */
    @TableField(exist = false)
    private Integer techOrder;

    /** 科技加成·理性 */
    @TableField(exist = false)
    private Integer techReason;

    /** 科技加成·自然 */
    @TableField(exist = false)
    private Integer techNature;

    // ---------------- 价值观增减（计算属性，不落库） ----------------

    /** 已选择的价值观尺度 ID 列表（每条轴一项） */
    @TableField(exist = false)
    private java.util.List<Long> valueIds;

    /** 价值观增减·毁灭 */
    @TableField(exist = false)
    private Integer valueDestruction;

    /** 价值观增减·融合 */
    @TableField(exist = false)
    private Integer valueFusion;

    /** 价值观增减·秩序 */
    @TableField(exist = false)
    private Integer valueOrder;

    /** 价值观增减·理性 */
    @TableField(exist = false)
    private Integer valueReason;

    /** 价值观增减·自然 */
    @TableField(exist = false)
    private Integer valueNature;

    // ---------------- 联盟加成（计算属性，不落库） ----------------

    /** 所属联盟 ID 列表 */
    @TableField(exist = false)
    private java.util.List<Long> allianceIds;

    /** 联盟加成·毁灭 */
    @TableField(exist = false)
    private Integer allianceDestruction;

    /** 联盟加成·融合 */
    @TableField(exist = false)
    private Integer allianceFusion;

    /** 联盟加成·秩序 */
    @TableField(exist = false)
    private Integer allianceOrder;

    /** 联盟加成·理性 */
    @TableField(exist = false)
    private Integer allianceReason;

    /** 联盟加成·自然 */
    @TableField(exist = false)
    private Integer allianceNature;

    // ---------------- 外交 ----------------

    /** 采用的外交姿态 ID（来自 t_diplomacy_stance，决定外交影响表使用哪一页） */
    private Long diplomacyStanceId;

    /** 创建时间 */
    private LocalDateTime createdAt;

    /** 更新时间 */
    private LocalDateTime updatedAt;

    /**
     * 计算社会发展度。Lombok 生成 getter 时会保留此方法，
     * Jackson 序列化会将其作为 socialDevelopment 字段输出。
     */
    public Integer getSocialDevelopment() {
        if (!com.fantasy.world.util.GlobalConfigRuntime.ideologyEnabled()) {
            return nvl(manualSocialDevelopment);
        }
        return nvl(polityDestruction) + nvl(techDestruction) + nvl(valueDestruction)
                + nvl(allianceDestruction)
                + nvl(polityFusion) + nvl(techFusion) + nvl(valueFusion)
                + nvl(allianceFusion)
                + nvl(polityOrder) + nvl(techOrder) + nvl(valueOrder)
                + nvl(allianceOrder)
                + nvl(polityReason) + nvl(techReason) + nvl(valueReason)
                + nvl(allianceReason)
                + nvl(polityNature) + nvl(techNature) + nvl(valueNature)
                + nvl(allianceNature);
    }

    /**
     * 阵营当前时代：由社会发展度推导，Jackson 序列化为 era 字段供前端展示。
     */
    public String getEra() {
        return com.fantasy.world.common.Era.eraOf(getSocialDevelopment());
    }

    private static int nvl(Integer value) {
        return value == null ? 0 : value;
    }
}
