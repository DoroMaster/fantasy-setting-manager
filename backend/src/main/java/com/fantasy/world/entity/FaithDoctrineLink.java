package com.fantasy.world.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 * 派系与派系组织的多选关联（复合主键：派系 + 派系组织）。
 * faith_id 为兼容字段，写入所属信仰 ID。
 */
@Data
@TableName("t_faith_doctrine_link")
public class FaithDoctrineLink {

    /** 兼容字段：所属信仰 ID */
    private Long faithId;

    /** 派系 ID */
    @TableField("sect_id")
    private Long sectId;

    private Long doctrineId;
}
