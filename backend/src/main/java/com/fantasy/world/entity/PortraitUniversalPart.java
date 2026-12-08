package com.fantasy.world.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** 通用形象部件：跨模板共享的背景或配件贴片，按锚点叠加并按 Z 层排序合成。 */
@Data
@TableName("t_portrait_universal_part")
public class PortraitUniversalPart {

    @TableId(type = IdType.AUTO)
    private Long id;
    /** BACKGROUND / ACCESSORY */
    private String library;
    private String code;
    private String name;
    private String imageUrl;
    private String description;
    /** ANY / MALE / FEMALE / HERMAPHRODITE */
    private String gender;
    private Integer anchorX;
    private Integer anchorY;
    private Integer offsetX;
    private Integer offsetY;
    @JsonProperty("scale")
    @TableField("part_scale")
    private BigDecimal partScale;
    @JsonProperty("scaleX")
    @TableField("scale_x")
    private BigDecimal scaleX = BigDecimal.ONE;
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
