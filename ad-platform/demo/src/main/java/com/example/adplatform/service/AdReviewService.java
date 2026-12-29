package com.example.adplatform.service;

import java.util.List;

import com.example.adplatform.domain.AdStatus;
import com.example.adplatform.dto.PendingAd;
import com.example.adplatform.repository.AdRepository;
import org.springframework.stereotype.Service;

@Service
public class AdReviewService {

    private final AdRepository adRepo;

    public AdReviewService(AdRepository adRepo) {
        this.adRepo = adRepo;
    }

    public List<PendingAd> findPendingAds() {
        return adRepo.findAllByStatusOrderByIdAsc(AdStatus.PENDING).stream()
                .map(ad -> new PendingAd(ad.getId(), ad.getName(), ad.getCategory(),
                        ad.getImgUrl(), ad.getBudget(), ad.getVersion()))
                .toList();
    }

    public boolean approve(long adId, long version) {
        int rows = adRepo.approvePendingAd(adId, version);
        return rows == 1;
    }

    public boolean reject(long adId, long version, String reason) {
        if (reason == null || reason.isBlank()) {
            throw new IllegalArgumentException("请填写拒绝原因");
        }

        String cleanReason = reason.strip();
        if (cleanReason.length() > 255) {
            throw new IllegalArgumentException("拒绝原因最多 255 个字符");
        }

        return adRepo.rejectPendingAd(adId, version, cleanReason) == 1;
    }
}
