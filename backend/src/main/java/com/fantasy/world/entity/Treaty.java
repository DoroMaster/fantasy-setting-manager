package com.fantasy.world.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/** 合约。签订与撕毁时间关联历法年月日。 */
@Data
@TableName("t_treaty")
public class Treaty {

    @TableId(type = IdType.AUTO)
    private Long id;
    private String code;
    private String name;
    private String content;
    private String color;

    private Long signCalendarId;
    private Integer signCalendarYear;
    private Integer signCalendarMonth;
    private Integer signCalendarDay;
    private Long breakCalendarId;
    private Integer breakCalendarYear;
    private Integer breakCalendarMonth;
    private Integer breakCalendarDay;

    private Integer sortOrder;
    private Boolean enabled;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    @TableField(exist = false)
    private List<TreatyParty> parties;
    @TableField(exist = false)
    private Integer signAbsoluteYear;
    @TableField(exist = false)
    private Integer breakAbsoluteYear;
    @TableField(exist = false)
    private String signCalendarName;
    @TableField(exist = false)
    private String breakCalendarName;
}
