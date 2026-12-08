package com.fantasy.world.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 世界行省：若干地块的逻辑编组，只改变归属，不改变地块自身的地形/地貌/资源。
 *
 * <p>一个地块至多属于一个行省；行省与地块通过 world_id 约束在同一世界内，
 * 不建物理外键，以便批量导入与重新生成。</p>
 */
@Data
@TableName("t_hex_province")
public class HexProvince {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long worldId;

    /** 行省名称，同一世界内唯一 */
    private String name;

    /** 可选代号 */
    private String code;

    /** PROVINCE / CAPITAL / AUTONOMY / COLONY / FRONTIER */
    private String type;

    /** 画布着色与图例颜色，#RRGGBB */
    private String color;

    /** 所属阵营，可为空 */
    @TableField("faction_id")
    private Long factionId;

    /** 说明 */
    private String description;

    @TableField("sort_order")
    private Integer sortOrder;

    /** 接口列表中的成员地块数，非数据库列 */
    @TableField(exist = false)
    private Long tileCount;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
