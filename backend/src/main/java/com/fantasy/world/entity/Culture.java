package com.fantasy.world.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * 文化：社群意识形态模块，独立于种族。种族特性仅描述生理事实，文化描述社群如何思考与组织生活。
 *
 * <p>parent_id 表达「主文化 -> 亚文化」关系：为空表示主文化，非空表示亚文化（可多级）。</p>
 */
@Data
@TableName("t_culture")
public class Culture {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 文化名称 */
    private String name;

    /** 简介 */
    private String description;

    /** 载体规模：村落 / 城邦 / 帝国 / 教团 / 游牧部族 */
    private String communityScale;

    /** 核心信条 */
    private String creed;

    /** 发源地 */
    private String origin;

    /** 流传地域 */
    private String region;

    /** 主要载体 */
    private String carrier;

    /** 精神特质编码（CultureEthos），每种文化至多一项；NULL 表示未选择 */
    private String ethos;

    /** 所属主文化ID（亚文化指向主文化），为空表示主文化 */
    private Long parentId;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

    /** 文化价值观选择：axisId -> optionId（查询时回填） */
    @TableField(exist = false)
    private Map<Long, Long> valueChoices;

    /** 文化习俗制度（查询时回填） */
    @TableField(exist = false)
    private List<CultureCustom> customs;

    /** 文化引用关系（查询时回填） */
    @TableField(exist = false)
    private List<CultureReference> references;

    /** 可选的通用价值轴（详情时回填，含五个尺度） */
    @TableField(exist = false)
    private List<ValueAxis> availableAxes;

    /** 引用该文化的阵营数量（列表时回填） */
    @TableField(exist = false)
    private Integer referenceCount;

    /** 主文化名称（查询时回填） */
    @TableField(exist = false)
    private String parentName;

    /** 直接下级亚文化数量（列表时回填） */
    @TableField(exist = false)
    private Integer subCultureCount;
}
