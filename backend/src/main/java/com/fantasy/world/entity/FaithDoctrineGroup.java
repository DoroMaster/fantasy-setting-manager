package com.fantasy.world.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 派系组织分组：位于四大分类与具体选项之间，可独立增删改。
 * 例：生活方式 → 婚姻制度 → 一夫一妻 / 多偶婚制 / …
 */
@Data
@TableName("t_faith_doctrine_group")
public class FaithDoctrineGroup {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 分组代号，全局唯一 */
    private String code;

    /** 所属大类：GOAL / ORGANIZATION / RITUAL / LIFESTYLE */
    private String category;

    /** 分组名称，如婚姻制度 */
    private String name;

    /** 分组说明 */
    private String description;

    /** 同类内展示顺序 */
    private Integer sortOrder;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
