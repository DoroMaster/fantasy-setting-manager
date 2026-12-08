package com.fantasy.world.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 价值观轴上的一个尺度（固定五档之一）
 *
 * <p>五项社会理念增减之和必须为 0：价值观只在不同理念之间重新分配，
 * 不会改变「社会发展度 = 政体贡献 + 科技产出」这一既有公式。</p>
 */
@Data
@TableName("t_value_option")
public class ValueOption {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 所属价值观轴ID */
    private Long axisId;

    /** 尺度代号：EXTREME_A / MODERATE_A / NEUTRAL / MODERATE_B / EXTREME_B */
    private String code;

    /** 尺度名称，如「极端进攻」 */
    private String name;

    /** 尺度说明 */
    private String description;

    /** 增减·毁灭 */
    private Integer destruction;

    /** 增减·融合 */
    private Integer fusion;

    /** 增减·秩序（SQL 保留字，需转义） */
    @TableField("`order`")
    private Integer order;

    /** 增减·理性 */
    private Integer reason;

    /** 增减·自然 */
    private Integer nature;

    /** 尺度顺序 1-5 */
    private Integer sortOrder;

    /** 创建时间 */
    private LocalDateTime createdAt;

    /** 更新时间 */
    private LocalDateTime updatedAt;

    /** 按索引取增减值：0 毁灭 / 1 融合 / 2 秩序 / 3 理性 / 4 自然 */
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

    /** 五项增减之和 */
    public int effectSum() {
        int sum = 0;
        for (int i = 0; i < 5; i++) {
            sum += effect(i);
        }
        return sum;
    }

    private static int nvl(Integer value) {
        return value == null ? 0 : value;
    }
}
