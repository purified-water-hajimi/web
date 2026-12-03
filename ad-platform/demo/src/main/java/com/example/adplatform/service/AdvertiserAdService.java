package com.example.adplatform.service;

import java.util.List;

import org.springframework.stereotype.Service;

@Service
public class AdvertiserAdService {

    public List<AdRow> findMyAds(AdStatus status) {
        List<AdRow> ads = List.of(
                new AdRow("运动鞋广告", AdStatus.PENDING),
                new AdRow("衣服广告", AdStatus.APPROVED),
                new AdRow("篮球广告", AdStatus.REJECTED));

        if (status == null) {
            return ads;
        }

        return ads.stream()
                .filter(ad -> ad.status() == status)
                .toList();
    }

    public record AdRow(String name, AdStatus status) {
    }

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
}