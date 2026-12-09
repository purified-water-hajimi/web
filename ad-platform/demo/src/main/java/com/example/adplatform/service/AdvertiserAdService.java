package com.example.adplatform.service;

import java.math.BigDecimal;
import java.net.URI;
import java.net.URISyntaxException;
import java.util.List;

import com.example.adplatform.persistence.Ad;
import com.example.adplatform.persistence.AdRepository;
import com.example.adplatform.service.AdvertiserAdService.AdStatus;

import org.springframework.stereotype.Service;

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
                .map(ad -> {
                    AdStatus adStatus = AdStatus.valueOf(ad.getStatus());
                    String reason = adStatus == AdStatus.REJECTED
                            ? ad.getRejectionReason()
                            : null;
                    return new AdRow(ad.getName(), adStatus, reason);
                })
                .toList();
    }

    public record AdRow(String name, AdStatus status, String rejectionReason) {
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

    public void submitAd(String name, String creativeUrl, BigDecimal budgetAmount) {
        String cleanName = name.strip();
        String cleanUrl = creativeUrl.strip();

        if (cleanName.isEmpty() || cleanName.length() > 120) {
            throw new IllegalArgumentException("广告名称应为 1 到 120 个字符");
        }
        if (cleanUrl.length() > 500) {
            throw new IllegalArgumentException("素材地址最多 500 个字符");
        }

        if (!isHttpUrl(cleanUrl)) {
            throw new IllegalArgumentException("请填写完整的 HTTP 或 HTTPS 素材地址");
        }

        if (budgetAmount.signum() <= 0 || budgetAmount.scale() > 2
                || budgetAmount.compareTo(new BigDecimal("9999999999.99")) > 0) {
            throw new IllegalArgumentException("预算要大于 0，最多两位小数，并且不能超出数据库范围");
        }

        adRepository.save(new Ad(DEMO_MERCHANT_ID, cleanName, cleanUrl, budgetAmount));
    }

    private static boolean isHttpUrl(String value) {
        try {
            URI uri = new URI(value);
            String scheme = uri.getScheme();
            return uri.getHost() != null
                    && ("http".equalsIgnoreCase(scheme) || "https".equalsIgnoreCase(scheme));
        } catch (URISyntaxException ex) {
            return false;
        }
    }
}
