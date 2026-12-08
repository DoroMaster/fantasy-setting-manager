package com.fantasy.world.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fantasy.world.dto.AllianceCohesionGrowth;
import com.fantasy.world.dto.AllianceCohesionStep;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * 阵营联盟：由一个阵营发起、多个阵营共同加入的多阵营组织。
 *
 * <p>联盟目的以 JSON 数组存于 purpose_ids，团结度与等级为计算属性；
 * 成员、目的、自定义团结度条目、规则与理念选择由关联表维护。</p>
 */
@Data
@TableName("t_alliance")
public class Alliance {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String code;
    private String name;
    private String description;
    private Long founderFactionId;
    private String purposeIds;
    private Integer cohesion;
    private Integer level;
    private String color;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    /** 目的代号列表（由 purpose_ids 解析，不落库） */
    @TableField(exist = false)
    private List<String> purposeCodes;

    /** 目的明细（不落库） */
    @TableField(exist = false)
    private List<AlliancePurpose> purposes;

    /** 成员阵营 ID 列表（不落库） */
    @TableField(exist = false)
    private List<Long> memberFactionIds;

    /** 成员明细（不落库） */
    @TableField(exist = false)
    private List<AllianceMember> members;

    /** 自定义团结度条目（不落库） */
    @TableField(exist = false)
    private List<AllianceCohesionFactor> cohesionFactors;

    /** 联盟规则（不落库） */
    @TableField(exist = false)
    private List<AllianceRule> rules;

    /** 已设置的联盟原则与等级（不落库） */
    @TableField(exist = false)
    private List<AllianceIdeologySelection> ideologySelections;

    /** 已选的联盟价值观（不落库） */
    @TableField(exist = false)
    private List<AllianceValueSelection> valueSelections;

    /** 六项团结度条目得分（不落库） */
    @TableField(exist = false)
    private Map<String, Integer> cohesionDetails;

    /** 六项团结度条目的计算过程（不落库） */
    @TableField(exist = false)
    private List<AllianceCohesionStep> cohesionSteps;

    /** 六项团结度条目的共同衰减规则说明（不落库） */
    @TableField(exist = false)
    private AllianceCohesionGrowth cohesionGrowth;

    /** 按五项社会理念汇总的成员加成（不落库） */
    @TableField(exist = false)
    private Map<String, Integer> ideologyBonus;
}
