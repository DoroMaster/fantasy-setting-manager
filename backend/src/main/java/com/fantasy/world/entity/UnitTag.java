package com.fantasy.world.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 单位标签（全局库）：给训练操典、单位图纸与单位打上的可复用分类标记。
 * 操典单位固定继承操典标签，制造单位固定继承单位图纸标签。
 */
@Data
@TableName("t_unit_tag")
public class UnitTag {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 稳定代码 */
    private String code;

    /** 标签名称 */
    private String name;

    /** 说明（解释名称的含义与内容） */
    private String description;

    /** 标签色值 */
    private String color;

    /** 展示顺序 */
    private Integer sortOrder;

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
