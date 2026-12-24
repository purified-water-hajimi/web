package com.example.adplatform.service;

import java.math.BigDecimal;
import java.net.URI;
import java.net.URISyntaxException;
import java.util.List;
import java.util.Optional;

import com.example.adplatform.domain.AdStatus;
import com.example.adplatform.domain.Category;
import com.example.adplatform.dto.AdEdit;
import com.example.adplatform.dto.AdRow;
import com.example.adplatform.entity.Ad;
import com.example.adplatform.repository.AdRepository;
import com.example.adplatform.repository.BillRepo;
import org.springframework.stereotype.Service;

@Service
public class AdvertiserAdService {

    private static final BigDecimal MAX_BUDGET = new BigDecimal("9999999999.99");

    private final AdRepository adRepo;

    private final BillRepo bills;

    public AdvertiserAdService(AdRepository adRepo, BillRepo bills) {
        this.bills = bills;
        this.adRepo = adRepo;
    }

    public List<AdRow> findMyAds(long merchantId, AdStatus status) {
        List<Ad> ads;
        if (status == null) {
            ads = adRepo.findAllByMerchantIdOrderByIdAsc(merchantId);
        } else {
            ads = adRepo.findAllByMerchantIdAndStatusOrderByIdAsc(
                    merchantId, status);
        }

        var stats = bills.byAd(merchantId);
        return ads.stream().map(ad -> toRow(ad,
                stats.getOrDefault(ad.getId().toString(), BillRepo.Stats.ZERO))).toList();
    }

    private static AdRow toRow(Ad ad, BillRepo.Stats sum) {
        String reason = ad.getStatus() == AdStatus.REJECTED ? ad.getRejectionReason() : null;
        var left = ad.getBudget() == null ? null : ad.getBudget().subtract(sum.total());
        return new AdRow(ad.getId(), ad.getName(), ad.getStatus(), reason, ad.getCategory(),
                sum.views(), sum.clicks(), sum.total(), left);
    }

    public Optional<AdEdit> findRejected(long merchantId, long adId) {
        return adRepo.findByIdAndMerchantIdAndStatus(adId, merchantId, AdStatus.REJECTED)
                .map(ad -> new AdEdit(ad.getName(), ad.getRejectionReason(),
                        ad.getImgUrl(), ad.getBudget()));
    }

    public void submitAd(long merchantId, String name, String imgUrl, BigDecimal budget, String category) {
        String target = category == null ? Category.GENERAL : category;
        if (!Category.TARGETS.contains(target)) {
            throw new IllegalArgumentException("请选择有效的投放类目");
        }
        String cleanName = name.strip();
        if (cleanName.isEmpty() || cleanName.length() > 120) {
            throw new IllegalArgumentException("广告名称应为 1 到 120 个字符");
        }
        String cleanUrl = checkCreative(imgUrl, budget);
        adRepo.save(new Ad(merchantId, cleanName, cleanUrl, budget, target));
    }

    public boolean ownsAd(long merchantId, long adId) {
        return adRepo.existsByIdAndMerchantId(adId, merchantId);
    }

    public boolean resubmitAd(long merchantId, long adId, String imgUrl, BigDecimal budget) {
        String cleanUrl = checkCreative(imgUrl, budget);
        return adRepo.resubmitRejectedAd(adId, merchantId, cleanUrl, budget) == 1;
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
