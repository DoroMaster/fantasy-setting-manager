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
 * 信仰派系：从属于某个信仰，拥有自己的派系组织与价值观选择。
 *
 * <p>信仰与派系是两种对象：信仰保存基础设定与经典，派系保存四类派系组织（派系目标 / 组织方式 / 礼仪戒律 / 生活方式）与价值观档位。
 * 派系创建时默认认可所属信仰的经典，之后可独立增删，也可认可信仰未收录的经典。
 * 派系沿用所属信仰的信仰特有价值观轴。</p>
 */
@Data
@TableName("t_faith_sect")
public class FaithSect {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 所属信仰 ID */
    private Long faithId;

    /** 派系代号，全局唯一 */
    private String code;

    /** 派系名称 */
    private String name;

    /** 派系简介 */
    private String description;

    /** 起源与形成 */
    private String origin;

    /** 主要流行地区 */
    private String region;

    /** 象征物 */
    private String symbol;

    /** 同信仰内展示顺序 */
    private Integer sortOrder;

    /** 是否为所属信仰的正统派系（每个信仰至多一个） */
    private Boolean isOrthodox;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

    /** 列表回填：所属信仰名称 */
    @TableField(exist = false)
    private String faithName;

    /** 列表回填：派系组织数量 */
    @TableField(exist = false)
    private Integer doctrineCount;

    /** 列表回填：认可经典数量 */
    @TableField(exist = false)
    private Integer classicCount;

    /** 详情回填：该派系认可的全局经典 ID 列表（可与信仰经典不同） */
    @TableField(exist = false)
    private List<Long> classicIds;

    /** 详情回填：认可经典完整信息（含理念与叠加影响，按派系内顺序） */
    @TableField(exist = false)
    private List<FaithClassic> classics;

    /** 详情回填：该派系选择的派系组织 ID 列表 */
    @TableField(exist = false)
    private List<Long> doctrineIds;

    /** 详情回填：派系组织完整信息（按四大归类与子分类排序） */
    @TableField(exist = false)
    private List<FaithDoctrine> doctrines;

    /** 详情回填：axisId -> optionId */
    @TableField(exist = false)
    private Map<Long, Long> valueChoices;

    /** 详情回填：可用价值观轴（通用 + 所属信仰特有） */
    @TableField(exist = false)
    private List<ValueAxis> availableAxes;

    /** 详情回填：美德角色特质 ID 列表（最多 7 个） */
    @TableField(exist = false)
    private List<Long> virtueTraitIds;

    /** 详情回填：罪恶角色特质 ID 列表（最多 7 个） */
    @TableField(exist = false)
    private List<Long> viceTraitIds;

    /** 详情回填：美德角色特质完整信息 */
    @TableField(exist = false)
    private List<CharacterTrait> virtues;

    /** 详情回填：罪恶角色特质完整信息 */
    @TableField(exist = false)
    private List<CharacterTrait> vices;
}
