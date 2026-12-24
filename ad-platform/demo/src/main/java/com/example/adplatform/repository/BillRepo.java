package com.example.adplatform.repository;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class BillRepo {
    private final JdbcTemplate db;

    public BillRepo(JdbcTemplate db) {
        this.db = db;
    }

    public record Cost(long ad, BigDecimal left) {}
    public record Stats(long views, long clicks, BigDecimal total) {
        public static final Stats ZERO = new Stats(0, 0, BigDecimal.ZERO);
    }

    public Cost lock(long owner, String id) {
        return db.query("""
                SELECT a.id, a.budget_amount - COALESCE(p.spent, 0)
                FROM deliveries d JOIN slots s ON s.id=d.slot_id
                JOIN ads a ON a.id=d.ad_id LEFT JOIN ad_spend p ON p.ad_id=a.id
                WHERE d.id=? AND s.member_id=? FOR UPDATE
                """, (rs, i) -> new Cost(rs.getLong(1), rs.getBigDecimal(2)), id, owner)
                .stream().findFirst().orElse(null);
    }

    public boolean exists(long owner, String key, String id, String kind) {
        return !db.queryForList("""
                SELECT 1 FROM bills WHERE (member_id=? AND event_id=?)
                   OR (delivery_id=? AND kind=?) LIMIT 1
                """, Integer.class, owner, key, id, kind).isEmpty();
    }

    public boolean viewed(String id) {
        return !db.queryForList("SELECT 1 FROM bills WHERE delivery_id=? AND kind='view'",
                Integer.class, id).isEmpty();
    }

    public boolean charge(long owner, String key, String id, String kind, long ad, BigDecimal fee) {
        int rows = db.update("""
                INSERT IGNORE INTO bills(member_id,event_id,delivery_id,kind,amount)
                VALUES (?,?,?,?,?)
                """, owner, key, id, kind, fee);
        if (rows == 0) return false;
        db.update("""
                INSERT INTO ad_spend(ad_id,spent) VALUES (?,?)
                ON DUPLICATE KEY UPDATE spent=spent+?
                """, ad, fee, fee);
        return true;
    }

    public Map<String, Stats> bySlot(long owner) {
        return totals("""
                SELECT s.code, SUM(b.kind='view'), SUM(b.kind='click'), SUM(b.amount)
                FROM bills b JOIN deliveries d ON d.id=b.delivery_id JOIN slots s ON s.id=d.slot_id
                WHERE s.member_id=? GROUP BY s.code
                """, owner);
    }

    public Map<String, Stats> byAd(long owner) {
        return totals("""
                SELECT a.id, SUM(b.kind='view'), SUM(b.kind='click'), SUM(b.amount)
                FROM bills b JOIN deliveries d ON d.id=b.delivery_id JOIN ads a ON a.id=d.ad_id
                WHERE a.merchant_id=? GROUP BY a.id
                """, owner);
    }

    private Map<String, Stats> totals(String sql, long owner) {
        Map<String, Stats> result = new HashMap<>();
        db.query(sql, rs -> {
            result.put(rs.getString(1), new Stats(rs.getLong(2), rs.getLong(3), rs.getBigDecimal(4)));
        }, owner);
        return result;
    }
}
