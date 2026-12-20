package com.example.adplatform.dto;

import com.example.adplatform.domain.AdStatus;

public record AdRow(String name, AdStatus status, String reason) {
}
