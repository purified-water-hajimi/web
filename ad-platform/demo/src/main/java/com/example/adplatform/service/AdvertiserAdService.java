package com.example.adplatform.service;

import java.util.List;

import org.springframework.stereotype.Service;
import com.example.adplatform.persistence.Ad;
import com.example.adplatform.persistence.AdRepository;

@Service
public class AdvertiserAdService {

    private static final long DEMO_MERCHANT_ID = 1L;

    private final AdRepository adRepository;

    public AdvertiserAdService(AdRepository adRepository) {
        this.adRepository = adRepository;
    }

    public List<AdRow> findMyAds(AdStatus status) {
        List<Ad> ads;
        if (status == null) {
            ads = adRepository.findAllByMerchantIdOrderByIdAsc(DEMO_MERCHANT_ID);
        } else {
            ads = adRepository.findAllByMerchantIdAndStatusOrderByIdAsc(
                    DEMO_MERCHANT_ID, status.name());
        }

        return ads.stream()
                .map(ad -> new AdRow(ad.getName(), AdStatus.valueOf(ad.getStatus())))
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