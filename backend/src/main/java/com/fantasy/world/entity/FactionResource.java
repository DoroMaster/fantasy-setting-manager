package com.fantasy.world.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/** 阵营资源库存：以世界地图资源 code 为键记录持有量，制造时按图纸消耗。 */
@Data
@TableName("t_faction_resource")
public class FactionResource {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long factionId;

    /** 资源代码（对应世界地图资源目录 code） */
    private String resourceCode;

    /** 资源显示名 */
    private String resourceName;

    /** 持有数量（>=0） */
    private Integer amount;

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
