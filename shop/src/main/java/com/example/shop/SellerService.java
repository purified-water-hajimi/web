package com.example.shop;

import java.math.BigDecimal;
import java.util.List;
import java.util.NoSuchElementException;
import org.springframework.stereotype.Service;

@Service
public class SellerService {
    private static final List<String> CATEGORIES = List.of(
            "运动鞋", "篮球", "衣服", "裤子", "燕麦", "方便面", "坚果", "收纳箱", "咖啡机");
    private final SellerMapper sellers;

    public SellerService(SellerMapper sellers) {
        this.sellers = sellers;
    }

    public record Catalog(List<SellerMapper.Row> items, List<String> categories) {}

    public Catalog list(String owner) {
        return new Catalog(sellers.list(owner), CATEGORIES);
    }

    public void save(String owner, Long id, Item item) {
        String name = item.name() == null ? "" : item.name().strip();
        BigDecimal price = item.price();
        if (name.isBlank() || name.length() > 80 || item.category() == null
                || !CATEGORIES.contains(item.category()) || price == null || price.scale() > 2
                || price.signum() <= 0 || price.compareTo(new BigDecimal("99999999.99")) > 0) {
            throw new IllegalArgumentException();
        }
        var clean = new Item(name, item.category(), price);
        if (id == null) sellers.add(owner, clean);
        else if (sellers.edit(owner, id, clean) == 0) throw new NoSuchElementException();
    }

    public void toggle(String owner, long id, boolean listed) {
        if (sellers.toggle(owner, id, listed) == 0) throw new NoSuchElementException();
    }
}
