package com.fantasy.world.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 * 派系关系：任意两个派系之间的分歧度与外交态度。
 *
 * <p>关系无方向，sect_a_id 恒小于 sect_b_id。分歧度先由从属信仰、认可经典、异典、派系组织
 * 与价值观加权得到 divergence_base，再叠加正统派系六种外交态度带来的全局百分比修正
 * orthodox_modifier，最终分歧度落库到 divergence。界面按当前派系视角回填「对方派系」信息。</p>
 */
@Data
@TableName("t_faith_sect_relation")
public class FaithSectRelation {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 派系 A（较小 ID） */
    private Long sectAId;

    /** 派系 B（较大 ID） */
    private Long sectBId;

    /** 最终分歧度 0~100（已含正统修正） */
    private Integer divergence;

    /** 正统修正前的分歧度 0~100 */
    private Integer divergenceBase;

    /** 正统派系外交态度带来的全局百分比修正，如 25 表示 +25% */
    private Integer orthodoxModifier;

    /** 从属信仰造成的分歧，最高 40 */
    private Integer divergenceFaith;

    /** 认可经典造成的分歧，最高 30 */
    private Integer divergenceClassic;

    /** 异典分歧：同信仰内一方持有且对方不持有的非本信仰经典，最高 70 */
    private Integer divergenceExternal;

    /** 派系组织选项不同造成的分歧，最高 10 */
    private Integer divergenceDoctrine;

    /** 价值观造成的分歧，最高 30 */
    private Integer divergenceValue;

    /** 外交态度代码，见 SectDiplomacy */
    private String attitude;

    /** 关系备注 */
    private String note;

    private java.time.LocalDateTime createdAt;

    private java.time.LocalDateTime updatedAt;

    /** 视角回填：对方派系 ID */
    @TableField(exist = false)
    private Long otherSectId;

    /** 视角回填：对方派系名称 */
    @TableField(exist = false)
    private String otherSectName;

    /** 视角回填：对方所属信仰 ID */
    @TableField(exist = false)
    private Long otherFaithId;

    /** 视角回填：对方所属信仰名称 */
    @TableField(exist = false)
    private String otherFaithName;

    /** 视角回填：双方是否同属一个信仰 */
    @TableField(exist = false)
    private Boolean sameFaith;

    /** 视角回填：外交态度中文名 */
    @TableField(exist = false)
    private String attitudeLabel;

    /** 视角回填：是否满足视作异端的条件（同信仰且分歧度 >= 50） */
    @TableField(exist = false)
    private Boolean canBeHeretic;

    /** 视角回填：当前是否将对方视作异端 */
    @TableField(exist = false)
    private Boolean heretic;
}
