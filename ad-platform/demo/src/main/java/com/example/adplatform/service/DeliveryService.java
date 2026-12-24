package com.example.adplatform.service;

import java.util.UUID;

import com.example.adplatform.domain.Category;
import com.example.adplatform.repository.AdRepository;
import com.example.adplatform.repository.SlotRepo;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DeliveryService {
    private final SlotRepo slots;
    private final AdRepository ads;
    private final InterestService interests;

    public DeliveryService(SlotRepo slots, AdRepository ads, InterestService interests) {
        this.slots = slots;
        this.ads = ads;
        this.interests = interests;
    }

    public record Result(boolean filled, String deliveryId, Long adId, String name, String imgUrl) {}

    @Transactional
    public Result deliver(long owner, String code, String visitor) {
        Long slot = slots.active(owner, code);
        if (slot == null) return null;
        String category = interests.find(visitor).category();
        var ad = ads.pick(category == null ? Category.GENERAL : category, Category.GENERAL);
        if (ad.isEmpty()) return new Result(false, null, null, null, null);
        var item = ad.get();
        String id = UUID.randomUUID().toString();
        slots.recordDelivery(id, slot, item.getId(), visitor);
        return new Result(true, id, item.getId(), item.getName(), item.getImgUrl());
    }
}
