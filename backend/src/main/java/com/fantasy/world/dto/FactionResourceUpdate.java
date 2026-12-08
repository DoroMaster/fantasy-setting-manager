package com.fantasy.world.dto;

import lombok.Data;

import java.util.List;

/** 一次性保存阵营资源库存（整体重写） */
@Data
public class FactionResourceUpdate {

    private List<Item> resources;

    @Data
    public static class Item {
        private String resourceCode;
        private String resourceName;
        private Integer amount;
    }
}
