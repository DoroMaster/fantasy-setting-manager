package com.fantasy.world.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 全局习俗库条目：礼仪 / 婚俗 / 丧葬 / 节庆 / 膳食 / 服饰等，
 * 可被多个文化通过 {@link CultureCustomLink} 共同引用。
 */
@Data
@TableName("t_culture_custom")
public class CultureCustom {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 类别 */
    private String category;

    /** 条目标题 */
    private String title;

    /** 条目内容 */
    private String content;

    /** 库内展示顺序 */
    private Integer sortOrder;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

    /** 文化引用视图：被引用条目在习俗库中对应的 ID（非库表字段） */
    @TableField(exist = false)
    private Long customId;

    /** 文化引用视图：该文化内的展示顺序（非库表字段） */
    @TableField(exist = false)
    private Integer linkSortOrder;
}
