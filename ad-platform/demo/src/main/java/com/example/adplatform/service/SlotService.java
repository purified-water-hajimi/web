package com.example.adplatform.service;

import java.util.List;

import com.example.adplatform.entity.Slot;
import com.example.adplatform.repository.SlotRepo;
import org.springframework.stereotype.Service;

@Service
public class SlotService {
    private final SlotRepo slots;

    public SlotService(SlotRepo slots) {
        this.slots = slots;
    }

    public record Row(String code, String name, boolean enabled) {}

    public List<Row> list(long owner) {
        return slots.findByMemberIdOrderByIdDesc(owner).stream()
                .map(s -> new Row(s.getCode(), s.getName(), s.isEnabled())).toList();
    }

    public void create(long owner, String code, String name) {
        if (code == null || !code.matches("[a-z0-9][a-z0-9_-]{0,47}")) {
            throw new IllegalArgumentException("编号限 1 至 48 位小写字母、数字、短横线或下划线，以字母或数字开头");
        }
        if (name == null || name.isBlank() || name.strip().length() > 60) {
            throw new IllegalArgumentException("广告位名称限 1 至 60 字");
        }
        slots.save(new Slot(owner, code, name.strip()));
    }

    public boolean toggle(long owner, String code, boolean enabled) {
        return slots.toggle(owner, code, enabled) == 1;
    }
}
