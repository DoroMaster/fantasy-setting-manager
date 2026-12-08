package com.fantasy.world.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 * 经典与理念的多对多引用：一部经典可包含多个理念，同一理念也可出现在多部经典中。
 */
@Data
@TableName("t_faith_classic_ideal")
public class FaithClassicIdeal {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long classicId;

    private Long idealId;

    /** 该经典内的展示顺序 */
    private Integer sortOrder;
}
