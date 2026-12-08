package com.fantasy.world.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/** 角色形象模板：可复用，种族通过 portrait_template_id 绑定；亚种未绑定时继承主种族。 */
@Data
@TableName("t_portrait_template")
public class PortraitTemplate {

    @TableId(type = IdType.AUTO)
    private Long id;
    private String code;
    private String name;
    private String description;
    private Integer canvasWidth;
    private Integer canvasHeight;
    /** 统一锚点：所有部件按此点对齐 */
    private Integer anchorX;
    private Integer anchorY;
    private String backgroundColor;
    private Integer sortOrder;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    /** 查询时回填的部件列表（不落库） */
    @com.baomidou.mybatisplus.annotation.TableField(exist = false)
    private List<PortraitPart> parts;
}
