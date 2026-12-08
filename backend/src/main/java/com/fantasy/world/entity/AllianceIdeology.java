package com.fantasy.world.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/** 联盟原则库：联盟成员可以在联盟中获得的利益，五级效果为文字说明。 */
@Data
@TableName("t_alliance_ideology")
public class AllianceIdeology {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String code;
    private String name;
    private String description;

    /** 适用联盟目的代号 JSON 数组，空数组表示不限目的 */
    private String purposeCodes;

    /** 五级效果文字的 JSON 数组 */
    private String effects;

    private Integer sortOrder;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    /** 由 effects 解析，不落库 */
    @TableField(exist = false)
    private List<String> effectList;

    /** 由 purposeCodes 解析，不落库 */
    @TableField(exist = false)
    private List<String> purposeCodeList;
}
