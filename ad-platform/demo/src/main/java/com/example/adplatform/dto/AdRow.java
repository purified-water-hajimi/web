package com.example.adplatform.dto;

import com.example.adplatform.domain.AdStatus;

public record AdRow(long id, String name, AdStatus status, String reason, String category) {
}
