package com.example.adplatform.service;

import com.example.adplatform.domain.AdStatus;
import com.example.adplatform.persistence.Ad;

public record AdRow(String name, AdStatus status, String reason) {

    static AdRow from(Ad ad) {
        String reason = ad.getStatus() == AdStatus.REJECTED ? ad.getRejectionReason() : null;
        return new AdRow(ad.getName(), ad.getStatus(), reason);
    }
}
