package com.fantasy.world.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 世界地图目录项：地形 / 地貌 / 资源的可维护定义。
 *
 * <p>code 是地块中实际存储的代码，创建后保持不变；slot 是地块里保存的数组/位掩码序号，
 * 创建后同样不变且不复用，避免删除目录项后历史地块错位。label / color / allowedTerrains /
 * description / symbol / showOnMap 都可以编辑。allowedTerrains 以 JSON 数组字符串存储。</p>
 *
 * <p>layer 区分地表（SURFACE）、地下（UNDERGROUND）与双层通用（BOTH）；
 * portal 仅对 LANDMARK 有意义，表示它是地表与地下世界之间的通道。</p>
 */
@Data
@TableName("t_hex_catalog")
public class HexCatalogItem {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** TERRAIN / LANDFORM / RESOURCE */
    private String kind;

    private String code;

    private String label;

    private String color;

    /** JSON 数组字符串，例如 ["PLAIN","HILL"] */
    private String allowedTerrains;

    private String description;

    /** 地块中保存的稳定序号；地形/地貌为下标，资源为 31 位掩码下标 */
    private Integer slot;

    /** 地图符号；为空时地貌使用内置矢量图案、资源使用纯色圆点 */
    private String symbol;

    /** 地貌/资源是否绘制在地图上 */
    private Boolean showOnMap;

    /** SURFACE / UNDERGROUND / BOTH；地形只能为 SURFACE 或 UNDERGROUND */
    private String layer;

    /** 地标是否为地表 / 地下通道 */
    private Boolean portal;

    private Integer sortOrder;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
