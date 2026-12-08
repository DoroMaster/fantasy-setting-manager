package com.fantasy.world.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 * 文化与习俗库条目的引用：同一习俗可被多个文化引用，各文化独立排序。
 */
@Data
@TableName("t_culture_custom_link")
public class CultureCustomLink {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long cultureId;

    private Long customId;

    /** 该文化内的展示顺序 */
    private Integer sortOrder;
}
