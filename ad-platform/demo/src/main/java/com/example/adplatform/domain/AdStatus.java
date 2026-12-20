package com.example.adplatform.domain;

public enum AdStatus {
    PENDING("待审核"),
    APPROVED("审核通过"),
    REJECTED("审核拒绝");

    private final String label;

    AdStatus(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }
}
