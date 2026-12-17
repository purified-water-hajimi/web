package com.example.adplatform.service;

import com.example.adplatform.persistence.AdRepository;
import org.springframework.stereotype.Service;
import java.util.List;
import com.example.adplatform.persistence.Ad;

@Service
public class AdReviewService {

    private final AdRepository adRepository;

    public AdReviewService(AdRepository adRepository) {
        this.adRepository = adRepository;
    }

    public List<Ad> findPendingAds() {
    return adRepository.findAllByStatusOrderByIdAsc("PENDING");
}

    public boolean approve(long adId) {
        int updatedRows = adRepository.approvePendingAd(adId);
        return updatedRows >= 1;
    }

    public boolean reject(long adId, String reason) {
        if (reason == null || reason.isBlank()) {
            throw new IllegalArgumentException("请填写拒绝原因");
        }

        String cleanReason = reason.strip();
        if (cleanReason.codePointCount(0, cleanReason.length()) > 255) {
            throw new IllegalArgumentException("拒绝原因最多 255 个字符");
        }

        return adRepository.rejectPendingAd(adId, cleanReason) == 1;
    }
}