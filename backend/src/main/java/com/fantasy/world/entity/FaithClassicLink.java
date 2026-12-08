package com.fantasy.world.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 * 信仰与经典库的引用：同一经典可被多个信仰引用，各信仰独立排序。
 */
@Data
@TableName("t_faith_classic_link")
public class FaithClassicLink {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long faithId;

    private Long classicId;

    /** 该信仰内的展示顺序 */
    private Integer sortOrder;
}
