package com.fantasy.world.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 信仰理念库中的理念：对神性、宇宙、伦理、社会等主题的基本看法。
 * 全局设定，可被多部 {@link FaithClassic} 通过 t_faith_classic_ideal 共同引用。
 *
 * <p>每条理念产生五项社会理念增减，每项 -5~5，五项合计恒为 0：
 * 理念只重分配倾向，不改变「社会发展度 = 政体贡献 + 科技产出 + 价值观增减」公式。</p>
 */
@Data
@TableName("t_faith_ideal")
public class FaithIdeal {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 理念代号，全局唯一 */
    private String code;

    /** 类型：THEOLOGY / COSMOLOGY / ETHICS / SOCIETY / LIFE / MAGIC / RITUAL / WAR / KNOWLEDGE / NATURE / OTHER */
    private String category;

    /** 理念名称 */
    private String name;

    /** 理念说明：信仰如何解释这一主题 */
    private String description;

    /** 影响与表现 */
    private String effects;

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

    /** 类型内展示顺序 */
    private Integer sortOrder;

    private LocalDateTime createdAt;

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

    /** 五项增减之和（合法理念恒为 0） */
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
