package com.fantasy.world.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 世界定居点：若干地块的逻辑编组，按规模分为村庄 / 乡镇 / 城市 / 城市群。
 *
 * <p>定居点只记录地块归属与展示属性；地形 / 地貌 / 资源仍由地块自身维护。
 * 一个地块至多属于一个定居点，但可以同时属于一个行省。</p>
 */
@Data
@TableName("t_hex_settlement")
public class HexSettlement {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long worldId;

    /** 定居点名称，同一世界内唯一 */
    private String name;

    /** 可选代号 */
    private String code;

    /** VILLAGE / TOWN / CITY / CITY_CLUSTER */
    private String type;

    /** 画布符号颜色，#RRGGBB */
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
