package com.fantasy.world.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 价值观轴
 *
 * <p>每条轴固定五个尺度（极端A / 一般A / 中立 / 一般B / 极端B）。
 * category=COMMON 的通用轴对所有场景开放；category=CULTURE 的文化特有轴归 culture_id 指定的文化所有，
 * 当某个阵营把该文化设为主流文化（按占比派生）或官方文化时，该轴才对该阵营开放；
 * category=FAITH 的信仰特有轴归 faith_id 指定的信仰所有，阵营把该信仰设为官方信仰时开放；
 * category=ALLIANCE_PURPOSE 的联盟目的特有轴归 purpose_id 指定的联盟目的所有，只有采用该目的的联盟可选。</p>
 */
@Data
@TableName("t_value_axis")
public class ValueAxis {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 轴代号，全局唯一 */
    private String code;

    /** 轴名称，如「进攻与防御」 */
    private String name;

    /** 轴说明 */
    private String description;

    /** 类别：COMMON 通用 / CULTURE 文化特有 / FAITH 信仰特有 / ALLIANCE_PURPOSE 联盟目的特有 */
    private String category;

    /** 时代限制：阵营时代不低于该值才可选择本轴 */
    private String era;

    /** 所属文化ID（仅文化特有轴使用；阵营以该文化为主流文化时开放） */
    private Long cultureId;

    /** 所属信仰ID（仅信仰特有轴使用；阵营以该信仰为官方信仰时开放） */
    private Long faithId;

    /** 所属联盟目的ID（仅联盟目的特有轴使用；采用该目的的联盟可选） */
    private Long purposeId;

    /** 左端倾向名称，如「进攻」 */
    private String leftName;

    /** 右端倾向名称，如「防御」 */
    private String rightName;

    /** 展示顺序 */
    private Integer sortOrder;

    /** 是否启用 */
    private Boolean enabled;

    /** 创建时间 */
    private LocalDateTime createdAt;

    /** 更新时间 */
    private LocalDateTime updatedAt;

    /** 该轴的五个尺度（查询时回填；新建时可一并提交） */
    @TableField(exist = false)
    private List<ValueOption> options;

    /** 阵营页可用尺度的白名单；为空表示五档全开（非数据库字段） */
    @TableField(exist = false)
    private List<Long> allowedOptionIds;
}
