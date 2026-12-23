package com.example.adplatform.dto;

public record MemberRow(long id, String name, String type, boolean enabled) {

    public String label() {
        return switch (type) {
            case "ADVERTISER" -> "电商";
            case "PUBLISHER" -> "媒体";
            default -> "未知类型";
        };
    }
}
