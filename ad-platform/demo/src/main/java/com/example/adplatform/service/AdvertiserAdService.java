package com.example.adplatform.service;

import java.math.BigDecimal;
import java.net.URI;
import java.net.URISyntaxException;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.example.adplatform.domain.AdStatus;
import com.example.adplatform.domain.Category;
import com.example.adplatform.dto.AdEdit;
import com.example.adplatform.dto.AdRow;
import com.example.adplatform.entity.Ad;
import com.example.adplatform.repository.AdRepository;
import com.example.adplatform.repository.BillRepo;
import com.example.adplatform.repository.SourceRepo;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.stereotype.Service;

@Service
public class AdvertiserAdService {

    private static final BigDecimal MAX_BUDGET = new BigDecimal("9999999999.99");

    private final AdRepository adRepo;

    private final BillRepo bills;

    private final SourceRepo sources;

    public AdvertiserAdService(AdRepository adRepo, BillRepo bills, SourceRepo sources) {
        this.sources = sources;
        this.bills = bills;
        this.adRepo = adRepo;
    }

    public record Review(long adId, String name, AdStatus status, String reason, BigDecimal budget, String imgUrl) {}

    public List<Review> reviews(long owner, long productId) {
        if (productId <= 0) throw new IllegalArgumentException("商品编号无效");
        return adRepo.byProduct(owner, productId).stream().map(row -> {
            var status = AdStatus.valueOf(row.getStatus());
            String reason = status == AdStatus.REJECTED ? row.getReason() : null;
            return new Review(row.getId(), row.getName(), status, reason, row.getBudget(), row.getImgUrl());
        }).toList();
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

    public record Receipt(long adId, AdStatus status, String message) {}

    private Receipt receipt(Ad ad) {
        return new Receipt(ad.getId(), ad.getStatus(), ad.getStatus() == AdStatus.PENDING
                ? "广告已提交，正在等待审核。" : ad.getStatus().label());
    }

    @Transactional
    public Receipt submitProduct(long owner, UUID key, long product, String name, String url,
                                 BigDecimal budget, String category) {
        if (key == null || product <= 0 || category == null || !Category.INTERESTS.contains(category)) {
            throw new IllegalArgumentException("商品来源或类目无效");
        }
        String img = checkCreative(url, budget);
        var link = sources.reserve(owner, key.toString(), product);
        if (link.adId() != null) {
            var ad = adRepo.findById(link.adId()).orElseThrow();
            if (link.productId() != product || !ad.getName().equals(name.strip())
                    || !ad.getCategory().equals(category) || !ad.getImgUrl().equals(img)
                    || ad.getBudget().compareTo(budget) != 0) {
                throw new IllegalArgumentException("请求编号已用于其他内容，请重新创建广告");
            }
            return receipt(ad);
        }
        var result = submitAd(owner, name, img, budget, category);
        sources.bind(owner, key.toString(), result.adId());
        return result;
    }

    public Receipt submitAd(long merchantId, String name, String imgUrl, BigDecimal budget, String category) {
        String target = category == null ? Category.GENERAL : category;
        if (!Category.TARGETS.contains(target)) {
            throw new IllegalArgumentException("请选择有效的投放类目");
        }
        String cleanName = name.strip();
        if (cleanName.isEmpty() || cleanName.length() > 120) {
            throw new IllegalArgumentException("广告名称应为 1 到 120 个字符");
        }
        String cleanUrl = checkCreative(imgUrl, budget);
        return receipt(adRepo.save(new Ad(merchantId, cleanName, cleanUrl, budget, target)));
    }

    public boolean ownsAd(long merchantId, long adId) {
        return adRepo.existsByIdAndMerchantId(adId, merchantId);
    }

    public boolean resubmitAd(long owner, long id, Long product, String url, BigDecimal budget) {
        if (product != null && !sources.linked(owner, product, id)) return false;
        return resubmitAd(owner, id, url, budget);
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
