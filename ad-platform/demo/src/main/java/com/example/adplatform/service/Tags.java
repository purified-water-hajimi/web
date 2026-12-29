package com.example.adplatform.service;

import java.text.Normalizer;
import java.util.*;

final class Tags {
    private record Sample(String category, String tag, Set<String> words) {}

    private static final List<Sample> DATA = """
            运动鞋 跑步 跑鞋 晨跑 夜跑 慢跑 跑步 马拉松 竞速
            运动鞋 球场 篮球鞋 球鞋 实战 高帮 篮球 羽毛球 网球
            运动鞋 户外 登山 徒步 防滑 越野 山地
            衣服 短袖 短袖 半袖 T恤 体恤
            衣服 保暖 羽绒 加绒 保暖 棉服
            裤子 运动 速干 训练 运动 跑步
            裤子 休闲 牛仔 休闲 宽松 直筒
            篮球 训练 练习 入门 训练 教学
            篮球 比赛 赛事 比赛 竞赛 联赛
            燕麦 即食 即食 免煮 冲泡 快熟
            燕麦 原粒 整粒 原粒 生燕麦 燕麦米
            方便面 香辣 香辣 麻辣 辣味 火鸡面
            方便面 清淡 清汤 清淡 鲜蔬 菌汤
            坚果 原味 原味 无盐 无添加
            坚果 混合 混合 每日坚果 组合 什锦
            收纳箱 折叠 折叠 可折 伸缩
            收纳箱 透明 透明 可视 透视
            咖啡机 意式 意式 浓缩 拿铁
            咖啡机 滴滤 滴滤 美式 滴漏
            """.lines().map(line -> line.split(" ", 3))
            .map(p -> new Sample(p[0], p[1], features(p[0], p[2]))).toList();
    private static final Map<String, Double> IDF = weights();
    private static final double GAP = 0.08;

    private Tags() {}

    private static Set<String> features(String category, String text) {
        var words = grams(text);
        words.removeAll(grams(category));
        return words;
    }

    private static Set<String> grams(String text) {
        Set<String> words = new HashSet<>();
        String norm = Normalizer.normalize(text, Normalizer.Form.NFKC).toUpperCase(Locale.ROOT);
        for (String part : norm.split("[^\\p{L}\\p{N}]+")) {
            for (int i = 1; i < part.length(); i++) words.add(part.substring(i - 1, i + 1));
        }
        return words;
    }

    private static Map<String, Double> weights() {
        Map<String, Double> counts = new HashMap<>();
        for (var row : DATA) {
            for (String word : row.words()) counts.merge(word, 1.0, Double::sum);
        }
        counts.replaceAll((word, n) -> 1 + Math.log((DATA.size() + 1) / (n + 1)));
        return Map.copyOf(counts);
    }

    private static double square(String word) {
        double w = IDF.get(word);
        return w * w;
    }

    static String infer(String category, String name) {
        if (category == null || name == null || name.isBlank()) return null;
        var words = features(category, name);
        words.retainAll(IDF.keySet());
        if (words.isEmpty()) return null;
        double size = words.stream().mapToDouble(Tags::square).sum();
        double best = 0;
        double next = 0;
        String tag = null;
        for (var row : DATA) {
            if (!row.category().equals(category)) continue;
            double dot = row.words().stream().filter(words::contains).mapToDouble(Tags::square).sum();
            double norm = row.words().stream().mapToDouble(Tags::square).sum();
            double score = dot / Math.sqrt(size * norm);
            if (score > best) {
                next = best;
                best = score;
                tag = row.tag();
            } else {
                next = Math.max(next, score);
            }
        }
        return best - next > GAP ? tag : null;
    }
}
