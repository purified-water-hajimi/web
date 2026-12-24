package com.example.adplatform.service;

import java.math.BigDecimal;
import java.util.UUID;

import com.example.adplatform.repository.BillRepo;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class BillService {
    private final BillRepo bills;

    public BillService(BillRepo bills) {
        this.bills = bills;
    }

    public record Event(UUID deliveryId, String eventId, String type) {}

    @Transactional
    public String report(long owner, Event event) {
        String key = event.eventId();
        String kind = event.type();
        if (event.deliveryId() == null || key == null || !key.matches("[a-zA-Z0-9_-]{1,64}")
                || !("view".equals(kind) || "click".equals(kind))) {
            throw new IllegalArgumentException("无效的广告事件");
        }
        String id = event.deliveryId().toString();
        var cost = bills.lock(owner, id);
        if (cost == null) return "forbidden";
        if (bills.exists(owner, key, id, kind)) return "duplicate";
        boolean click = kind.equals("click");
        if (click && !bills.viewed(id)) return "unseen";
        var fee = new BigDecimal(click ? "0.10" : "0.01");
        if (cost.left().compareTo(fee) < 0) return "exhausted";
        return bills.charge(owner, key, id, kind, cost.ad(), fee) ? "charged" : "duplicate";
    }
}
