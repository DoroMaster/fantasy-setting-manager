package com.fantasy.world.common;

import lombok.Data;

import java.io.Serializable;
import java.util.LinkedHashMap;
import java.util.Map;

/** 五项社会理念的整数值：毁灭 / 融合 / 秩序 / 理性 / 自然。 */
@Data
public class IdeologyValues implements Serializable {

    private int destruction;
    private int fusion;
    private int order;
    private int reason;
    private int nature;

    public IdeologyValues() {}

    public IdeologyValues(int destruction, int fusion, int order, int reason, int nature) {
        this.destruction = destruction;
        this.fusion = fusion;
        this.order = order;
        this.reason = reason;
        this.nature = nature;
    }

    public void add(IdeologyValues other) {
        if (other == null) return;
        destruction += other.destruction;
        fusion += other.fusion;
        order += other.order;
        reason += other.reason;
        nature += other.nature;
    }

    /** 按倍数累加，用于技能节点的多级加点 */
    public void addScaled(IdeologyValues other, int times) {
        if (other == null || times <= 0) return;
        destruction += other.destruction * times;
        fusion += other.fusion * times;
        order += other.order * times;
        reason += other.reason * times;
        nature += other.nature * times;
    }

    public boolean satisfies(Integer minDestruction, Integer minFusion, Integer minOrder,
                             Integer minReason, Integer minNature) {
        return meets(destruction, minDestruction) && meets(fusion, minFusion)
                && meets(order, minOrder) && meets(reason, minReason) && meets(nature, minNature);
    }

    /** 角色模块约定：NULL 或 0 均表示该理念不设下限；负数仍作为真实下限参与校验。 */
    private boolean meets(int value, Integer min) {
        return min == null || min <= 0 || value >= min;
    }

    public Map<String, Object> toMap() {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("destruction", destruction);
        map.put("fusion", fusion);
        map.put("order", order);
        map.put("reason", reason);
        map.put("nature", nature);
        return map;
    }
}
