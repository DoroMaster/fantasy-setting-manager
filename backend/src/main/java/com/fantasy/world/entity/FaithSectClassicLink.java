package com.fantasy.world.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 * 派系与经典库的引用：派系创建时默认继承所属信仰的经典，之后可独立增删，
 * 也可认可信仰未收录的经典。
 */
@Data
@TableName("t_faith_sect_classic_link")
public class FaithSectClassicLink {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long sectId;

    private Long classicId;

    /** 该派系内的展示顺序 */
    private Integer sortOrder;
}
