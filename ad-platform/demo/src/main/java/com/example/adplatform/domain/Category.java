package com.example.adplatform.domain;

import java.util.List;
import java.util.stream.Stream;

public final class Category {
    public static final String GENERAL = "通用";
    public static final List<String> INTERESTS = List.of(
            "运动鞋", "篮球", "衣服", "裤子", "燕麦", "方便面", "坚果", "收纳箱", "咖啡机");
    public static final List<String> TARGETS = Stream.concat(
            Stream.of(GENERAL), INTERESTS.stream()).toList();

    private Category() {}
}
