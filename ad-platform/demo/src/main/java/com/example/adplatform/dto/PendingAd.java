package com.example.adplatform.dto;

import java.math.BigDecimal;

public record PendingAd(long id, String name, String category, String imgUrl, BigDecimal budget, long version) {
}
