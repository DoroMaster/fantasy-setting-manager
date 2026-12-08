package com.fantasy.world.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 种族权利档位。unlockRightIds 以 JSON 数组字符串存库，表示选中本档后解锁的其他种族权利。
 */
@Data
@TableName("t_race_right_option")
public class RaceRightOption {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long rightId;
    private String code;
    private String name;
    private String description;

    /** 解锁的种族权利ID列表（JSON 数组字符串，库中为 TEXT） */
    private String unlockRightIds;

    /** 时代限制：阵营时代不低于该值才可选择本档位 */
    private String era;

    /** 所需科技 ID 列表（JSON 数组字符串，NULL/空表示不限） */
    private String reqTechIds;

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

    private Integer sortOrder;
    private LocalDateTime createdAt;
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

    /** 解析解锁目标 ID 列表（容错：空串、非 JSON 均视为空） */
    public List<Long> unlockTargets() {
        return parseIdList(unlockRightIds);
    }

    /** 解析所需科技 ID 列表（容错：空串、非 JSON 均视为空） */
    public List<Long> requiredTechIds() {
        return parseIdList(reqTechIds);
    }

    private static List<Long> parseIdList(String json) {
        List<Long> result = new ArrayList<>();
        if (json == null || json.trim().isEmpty()) {
            return result;
        }
        String text = json.trim();
        if (text.startsWith("[") && text.endsWith("]") && text.length() > 2) {
            for (String part : text.substring(1, text.length() - 1).split(",")) {
                try {
                    result.add(Long.valueOf(part.trim()));
                } catch (NumberFormatException ignored) {
                    // 跳过非法元素
                }
            }
        }
        return result;
    }
}
