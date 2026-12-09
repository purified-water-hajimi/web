package com.example.adplatform.service;

import com.example.adplatform.persistence.AdRepository;
import org.springframework.stereotype.Service;

@Service
public class AdReviewService {

    private final AdRepository adRepository;

    public AdReviewService(AdRepository adRepository) {
        this.adRepository = adRepository;
    }

    public boolean approve(long adId) {
        int updatedRows = adRepository.approvePendingAd(adId);
        return updatedRows >= 1;
    }
}