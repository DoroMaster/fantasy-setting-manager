package com.fantasy.world.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 * 世界地图目录槽位水位。删除目录项后槽位不回收，新条目从这里取下一个序号。
 */
@Data
@TableName("t_hex_catalog_slot")
public class HexCatalogSlot {

    @TableId
    private String kind;

    private Integer nextSlot;
}
