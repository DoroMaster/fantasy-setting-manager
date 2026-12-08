package com.fantasy.world.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/** 信仰派系的美德 / 罪恶：引用角色特质全局库，同一派系内每个特质只能归类一次。 */
@Data
@TableName("t_faith_sect_trait")
public class FaithSectTrait {

    public static final String KIND_VIRTUE = "VIRTUE";
    public static final String KIND_VICE = "VICE";

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 派系 ID */
    private Long sectId;

    /** 角色特质 ID */
    private Long traitId;

    /** 归类：VIRTUE 美德 / VICE 罪恶 */
    private String traitKind;

    /** 派系内展示顺序 */
    private Integer sortOrder;
}
