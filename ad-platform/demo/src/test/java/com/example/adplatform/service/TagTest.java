package com.example.adplatform.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.*;

class TagTest {
    @ParameterizedTest
    @CsvSource({
            "运动鞋,晨跑新品,跑步",
            "运动鞋,高帮篮球鞋,球场",
            "运动鞋,高山徒步鞋,户外",
            "篮球,室内外训练篮球,训练",
            "篮球,联赛用球,比赛",
            "衣服,纯棉圆领短袖,短袖",
            "衣服,羽绒夹克,保暖",
            "裤子,牛仔长裤,休闲",
            "裤子,速干短裤,运动",
            "燕麦,原味即食燕麦,即食",
            "燕麦,燕麦米,原粒",
            "方便面,香辣牛肉面,香辣",
            "方便面,菌汤面,清淡",
            "坚果,每日坚果,混合",
            "坚果,原味杏仁,原味",
            "收纳箱,可折收纳筐,折叠",
            "收纳箱,可视抽屉,透明",
            "咖啡机,美式机,滴滤",
            "咖啡机,拿铁机,意式"
    })
    void catalog(String category, String name, String tag) {
        assertEquals(tag, Tags.infer(category, name));
    }

    @Test
    void sameUse() {
        assertEquals("跑步", Tags.infer("运动鞋", "轻量网面跑鞋"));
        assertEquals("跑步", Tags.infer("运动鞋", "城市晨跑缓震款"));
        assertEquals("跑步", Tags.infer("运动鞋", "公园慢跑系列"));
        assertEquals("球场", Tags.infer("运动鞋", "高帮篮球鞋"));
    }

    @Test
    void skipCategory() {
        assertEquals("即食", Tags.infer("燕麦", "原味即食燕麦"));
        assertEquals("原味", Tags.infer("坚果", "原味坚果"));
        assertNull(Tags.infer("燕麦", "普通燕麦"));
        assertNull(Tags.infer("坚果", "精选坚果"));
    }

    @Test
    void normalize() {
        assertEquals("短袖", Tags.infer("衣服", "纯棉ｔ恤"));
        assertEquals("即食", Tags.infer("燕麦", "免煮早餐"));
        assertNull(Tags.infer("通用", "晨跑"));
        assertNull(Tags.infer("咖啡机", "意式 美式"));
    }

    @Test
    void noGuess() {
        assertNull(Tags.infer("衣服", "高帮篮球鞋"));
        assertNull(Tags.infer("运动鞋", "本季新品"));
        assertNull(Tags.infer("运动鞋", null));
    }
}
