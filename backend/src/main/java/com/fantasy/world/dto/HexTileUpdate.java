package com.fantasy.world.dto;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * 地块批量更新条目。resources 使用数组传入，服务端规范化为 JSON 字符串存储。
 */
@Data
public class HexTileUpdate {

    private Integer col;

    private Integer row;

    private String terrain;

    private String landform;

    private List<String> resources = new ArrayList<>();

    /** 地标代码；为空表示清除，一个地块至多一个 */
    private String landmark;

    /** 河流边位掩码（0..63）；为空按 0 处理 */
    private Integer riverEdges;

    private String note;
}
