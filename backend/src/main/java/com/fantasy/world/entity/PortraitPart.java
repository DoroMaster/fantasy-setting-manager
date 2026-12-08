package com.fantasy.world.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** 形象部件：透明底 PNG 贴片，HEAD 或 BODY，按锚点叠加合成。 */
@Data
@TableName("t_portrait_part")
public class PortraitPart {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long templateId;
    /** HEAD / BODY */
    private String partType;
    private String code;
    private String name;
    private String imageUrl;
    /** ANY / MALE / FEMALE / HERMAPHRODITE */
    private String gender;
    /** 图片内对齐点坐标 */
    private Integer anchorX;
    private Integer anchorY;
    private Integer offsetX;
    private Integer offsetY;
    /** 对外 JSON 字段名为 scale */
    @JsonProperty("scale")
    @TableField("part_scale")
    private BigDecimal partScale;
    /** 横向拉伸倍率（相对 scale），用于左右单向拉伸 */
    @JsonProperty("scaleX")
    @TableField("scale_x")
    private BigDecimal scaleX = BigDecimal.ONE;
    /** 纵向拉伸倍率（相对 scale），用于上下单向拉伸 */
    @JsonProperty("scaleY")
    @TableField("scale_y")
    private BigDecimal scaleY = BigDecimal.ONE;
    /** Z 层，数值越小越靠底层 */
    @JsonProperty("zIndex")
    private Integer zIndex;
    private Integer sortOrder;
    private Boolean enabled;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
