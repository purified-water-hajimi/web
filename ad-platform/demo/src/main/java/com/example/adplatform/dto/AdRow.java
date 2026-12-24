package com.example.adplatform.dto;

import com.example.adplatform.domain.AdStatus;
import java.math.BigDecimal;

public record AdRow(long id, String name, AdStatus status, String reason, String category,
                    long views, long clicks, BigDecimal spent, BigDecimal remaining) {
}
