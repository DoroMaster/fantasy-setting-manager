package com.fantasy.world.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/** 阵营装备库：仅通过装备图纸消耗资源制造，制造来源记录 blueprintId；历史登记数据保留 MANUAL 来源。 */
@Data
@TableName("t_faction_equipment")
public class FactionEquipment {

    /** 历史手动登记（新装备不再通过此来源创建） */
    public static final String SOURCE_MANUAL = "MANUAL";
    /** 图纸制造 */
    public static final String SOURCE_BLUEPRINT = "BLUEPRINT";

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long factionId;

    /** 装备名称 */
    private String name;

    /** 装备类别：武器/护甲/道具/消耗品/其他 */
    private String category;

    /** 装备槽位：主手/副手/身体/头部等 */
    private String slot;

    /** 材质，如 铁质/秘银 */
    private String material;

    /** 品质 */
    private String quality;

    /** 装备说明 */
    private String description;

    /** 来源 */
    private String source;

    /** 来源图纸ID（图纸制造时非空） */
    private Long blueprintId;

    /** 主要强化ID：每件装备最多一项 */
    private Long primaryEnhancementId;

    /** 次要强化ID列表（JSON 数组）：可多选 */
    private String secondaryEnhancementIds;

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
