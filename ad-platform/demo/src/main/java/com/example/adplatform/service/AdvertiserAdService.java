package com.example.adplatform.service;

import java.math.BigDecimal;
import java.net.URI;
import java.net.URISyntaxException;
import java.util.List;
import java.util.Optional;

import com.example.adplatform.domain.AdStatus;
import com.example.adplatform.dto.AdEdit;
import com.example.adplatform.dto.AdRow;
import com.example.adplatform.entity.Ad;
import com.example.adplatform.repository.AdRepository;
import org.springframework.stereotype.Service;

@Service
public class AdvertiserAdService {

    private static final long DEMO_MID = 1L;
    private static final BigDecimal MAX_BUDGET = new BigDecimal("9999999999.99");

    private final AdRepository adRepo;

    public AdvertiserAdService(AdRepository adRepo) {
        this.adRepo = adRepo;
    }

    public List<AdRow> findMyAds(AdStatus status) {
        List<Ad> ads;
        if (status == null) {
            ads = adRepo.findAllByMerchantIdOrderByIdAsc(DEMO_MID);
        } else {
            ads = adRepo.findAllByMerchantIdAndStatusOrderByIdAsc(
                    DEMO_MID, status);
        }

        return ads.stream().map(AdvertiserAdService::toRow).toList();
    }

    private static AdRow toRow(Ad ad) {
        String reason = ad.getStatus() == AdStatus.REJECTED ? ad.getRejectionReason() : null;
        return new AdRow(ad.getId(), ad.getName(), ad.getStatus(), reason);
    }

    public Optional<AdEdit> findRejected(long adId) {
        return adRepo.findByIdAndMerchantIdAndStatus(adId, DEMO_MID, AdStatus.REJECTED)
                .map(ad -> new AdEdit(ad.getName(), ad.getRejectionReason(),
                        ad.getImgUrl(), ad.getBudget()));
    }

    public void submitAd(String name, String imgUrl, BigDecimal budget) {
        String cleanName = name.strip();
        if (cleanName.isEmpty() || cleanName.length() > 120) {
            throw new IllegalArgumentException("广告名称应为 1 到 120 个字符");
        }
        String cleanUrl = checkCreative(imgUrl, budget);
        adRepo.save(new Ad(DEMO_MID, cleanName, cleanUrl, budget));
    }

    public boolean ownsAd(long adId) {
        return adRepo.existsByIdAndMerchantId(adId, DEMO_MID);
    }

    public boolean resubmitAd(long adId, String imgUrl, BigDecimal budget) {
        String cleanUrl = checkCreative(imgUrl, budget);
        return adRepo.resubmitRejectedAd(adId, DEMO_MID, cleanUrl, budget) == 1;
    }

    private static String checkCreative(String imgUrl, BigDecimal budget) {
        String cleanUrl = imgUrl == null ? "" : imgUrl.strip();
        if (cleanUrl.length() > 500) {
            throw new IllegalArgumentException("素材地址最多 500 个字符");
        }

        if (!isHttpUrl(cleanUrl)) {
            throw new IllegalArgumentException("请填写完整的 HTTP 或 HTTPS 素材地址");
        }

        if (budget == null || budget.signum() <= 0 || budget.scale() > 2
                || budget.compareTo(MAX_BUDGET) > 0) {
            throw new IllegalArgumentException("预算要大于 0，最多两位小数，并且不能超出数据库范围");
        }

        return cleanUrl;
    }

    private static boolean isHttpUrl(String value) {
        try {
            URI uri = new URI(value);
            String scheme = uri.getScheme();
            return uri.getHost() != null && uri.getPort() <= 65535
                    && ("http".equalsIgnoreCase(scheme) || "https".equalsIgnoreCase(scheme));
        } catch (URISyntaxException ex) {
            return false;
        }
    }
}
