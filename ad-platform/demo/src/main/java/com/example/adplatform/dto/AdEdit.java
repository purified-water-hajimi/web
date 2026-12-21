package com.example.adplatform.dto;

import java.math.BigDecimal;

public record AdEdit(String name, String reason, String imgUrl, BigDecimal budget) {
}
