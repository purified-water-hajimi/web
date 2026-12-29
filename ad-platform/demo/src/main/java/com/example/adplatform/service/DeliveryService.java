package com.example.adplatform.service;

import java.util.UUID;

import com.example.adplatform.domain.Category;
import com.example.adplatform.repository.AdRepository;
import com.example.adplatform.repository.SlotRepo;
import org.springframework.data.domain.Pageable;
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
        var profile = interests.find(visitor);
        String category = profile.category() == null ? Category.GENERAL : profile.category();
        String tag = profile.tag();
        var page = tag == null ? Pageable.ofSize(1) : Pageable.unpaged();
        var rows = ads.candidates(category, Category.GENERAL, page);
        if (rows.isEmpty()) return new Result(false, null, null, null, null);
        var item = rows.getFirst();
        if (tag != null) {
            for (var row : rows) {
                if (!category.equals(row.getCategory())) break;
                if (tag.equals(Tags.infer(category, row.getName()))) {
                    item = row;
                    break;
                }
            }
        }
        String id = UUID.randomUUID().toString();
        slots.recordDelivery(id, slot, item.getId(), visitor);
        return new Result(true, id, item.getId(), item.getName(), item.getImgUrl());
    }
}
