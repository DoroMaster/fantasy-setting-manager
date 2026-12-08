package com.fantasy.world.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 派系组织（CK3 Tenets 风格）：全局派系组织库，派系通过 t_faith_doctrine_link 多选引用。
 */
@Data
@TableName("t_faith_doctrine")
public class FaithDoctrine {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 派系组织代号，全局唯一 */
    private String code;

    /** 分类：GOAL 派系目标 / ORGANIZATION 组织方式 / RITUAL 礼仪戒律 / LIFESTYLE 生活方式（随所属分组派生） */
    private String category;

    /** 所属分组 ID（如「婚姻制度」），选项归属于分组而非直接归属于大类 */
    private Long groupId;

    /** 派系组织名称 */
    private String name;

    /** 派系组织说明（世界观规则） */
    private String description;

    /** 效果与影响 */
    private String effects;

    /** 分组内展示顺序 */
    private Integer sortOrder;

    /** 列表回填：所属分组名称 */
    @com.baomidou.mybatisplus.annotation.TableField(exist = false)
    private String groupName;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
